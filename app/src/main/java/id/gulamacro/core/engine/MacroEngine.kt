package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.ActionExecutor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** A macro runs once at a time. Events of [queuedTriggers] wait for their turn meanwhile, others are skipped. */
class MacroEngine(
    private val scope: CoroutineScope,
    private val macros: () -> List<Macro>,
    private val evaluator: ConstraintEvaluator,
    private val executors: Map<String, ActionExecutor>,
    private val variables: () -> Map<String, String>,
    private val queuedTriggers: Set<String>,
    private val awake: StayAwake,
    private val now: () -> Long,
    private val onStart: (macroId: String, trigger: String?) -> Unit,
    private val onResult: (ExecutionResult, RunDetails) -> Unit,
) {
    private enum class Turn { NOW, LATER, SKIPPED }

    private class Event(val trigger: TriggerConfig, val values: Map<String, String>)

    private val _running = MutableStateFlow(emptySet<String>())

    /** Events per running macro. Also the lock that keeps it in step with [running]. */
    private val waiting = mutableMapOf<String, ArrayDeque<Event>>()

    /** IDs of macros whose actions are running right now. */
    val running: StateFlow<Set<String>> = _running.asStateFlow()

    private val _lastRuns = MutableStateFlow(emptyMap<String, LastRun>())

    /** The latest run per macro ID, updated step by step. Kept in memory only: the stored log has the results. */
    val lastRuns: StateFlow<Map<String, LastRun>> = _lastRuns.asStateFlow()

    /** [data] describes the event, e.g. "percent" for a battery trigger. */
    fun onTrigger(trigger: TriggerConfig, data: Map<String, String> = emptyMap()) {
        val event = Event(trigger, data.mapKeys { (key, _) -> "trigger.$key" })
        macros().filter { it.startsOn(trigger) }.forEach { dispatch(it, event) }
    }

    /** Runs the actions now, as a user test run: triggers, constraints and the enabled switch are ignored. */
    fun runNow(macro: Macro) = start(macro, event = null)

    private fun Macro.startsOn(trigger: TriggerConfig) = enabled && trigger in triggers

    private fun dispatch(macro: Macro, event: Event) {
        val unmet = evaluator.firstUnmet(macro.constraints.map { it.resolve(event.values) })
        if (unmet == null) {
            start(macro, event)
        } else {
            onResult(ExecutionResult.ConstraintsNotMet(macro.id, unmet.type), RunDetails(event.trigger.type))
        }
    }

    private fun start(macro: Macro, event: Event?) {
        when (takeTurn(macro.id, event)) {
            Turn.NOW -> scope.launch { runWithWaiting(macro, event) }
            Turn.LATER -> Unit
            Turn.SKIPPED -> onResult(ExecutionResult.AlreadyRunning(macro.id), RunDetails(event?.trigger?.type))
        }
    }

    private fun takeTurn(id: String, event: Event?): Turn = synchronized(waiting) {
        val queue = waiting[id]
        when {
            queue == null -> {
                waiting[id] = ArrayDeque()
                // Before this returns: a receiver that fired the event only keeps the phone awake until then.
                awake.hold()
                _running.value += id
                Turn.NOW
            }
            event != null && event.trigger.type in queuedTriggers && queue.size < MAX_WAITING -> {
                queue += event
                Turn.LATER
            }
            else -> Turn.SKIPPED
        }
    }

    private suspend fun runWithWaiting(macro: Macro, first: Event?) {
        try {
            run(macro, first)
            while (true) {
                val event = nextWaiting(macro.id) ?: return
                // The user may have changed or turned off the macro while the event waited.
                macros().find { it.id == macro.id && it.startsOn(event.trigger) }?.let { run(it, event) }
            }
        } catch (e: Throwable) {
            finish(macro.id)
            throw e
        }
    }

    private suspend fun run(macro: Macro, event: Event?) {
        val trigger = event?.trigger?.type
        val startedAt = now()
        onStart(macro.id, trigger)
        _lastRuns.update { it + (macro.id to LastRun(macro.actions)) }
        val failure = runActions(macro.id, macro.actions, event?.values.orEmpty())
        // The user may change the clock meanwhile.
        val duration = (now() - startedAt).coerceAtLeast(0)
        onResult(failure ?: ExecutionResult.Completed(macro.id), RunDetails(trigger, duration, _lastRuns.value.getValue(macro.id).steps()))
    }

    private fun record(macroId: String, outcome: StepOutcome) = _lastRuns.update { runs ->
        val run = runs.getValue(macroId)
        runs + (macroId to run.copy(outcomes = run.outcomes + outcome))
    }

    /** Finishes the macro when nothing is waiting, in one step so that no event can slip in between. */
    private fun nextWaiting(id: String): Event? = synchronized(waiting) {
        waiting[id]?.removeFirstOrNull().also { if (it == null) finish(id) }
    }

    private fun finish(id: String) = synchronized(waiting) {
        waiting -= id
        _running.value -= id
        awake.release()
    }

    /** Runs the actions in order and returns the failure that stopped them, if any. */
    private suspend fun runActions(
        macroId: String,
        actions: List<ActionConfig>,
        triggerValues: Map<String, String>,
    ): ExecutionResult.Failed? {
        for (action in actions) {
            val branch = try {
                if (action.type == ActionConfig.IF) {
                    val conditionMet = isConditionMet(action, triggerValues)
                    record(macroId, StepOutcome.Branched(conditionMet))
                    if (conditionMet) action.then else action.otherwise
                } else {
                    execute(action, triggerValues)
                    record(macroId, StepOutcome.Done)
                    emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                val reason = e.message ?: e.javaClass.simpleName
                record(macroId, StepOutcome.Failed(reason))
                return ExecutionResult.Failed(macroId, action.type, reason)
            }
            runActions(macroId, branch, triggerValues)?.let { return it }
        }
        return null
    }

    // A condition the app cannot check throws: guessing "false" would run the Else actions.
    private fun isConditionMet(action: ActionConfig, triggerValues: Map<String, String>): Boolean {
        val condition = requireNotNull(action.condition) { "Missing condition" }
        return evaluator.isSatisfied(condition.resolve(triggerValues))
    }

    private suspend fun execute(action: ActionConfig, triggerValues: Map<String, String>) {
        val executor = requireNotNull(executors[action.type]) { "Unknown action type" }
        executor.execute(action.copy(params = action.params.substitute(variables() + triggerValues)))
    }

    private fun ConstraintConfig.resolve(triggerValues: Map<String, String>) =
        copy(params = params.substitute(variables() + triggerValues))

    companion object {
        const val MAX_WAITING = 20
    }
}
