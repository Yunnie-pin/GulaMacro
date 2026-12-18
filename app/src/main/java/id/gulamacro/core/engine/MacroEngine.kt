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

class MacroEngine(
    private val scope: CoroutineScope,
    private val macros: () -> List<Macro>,
    private val evaluator: ConstraintEvaluator,
    private val executors: Map<String, ActionExecutor>,
    private val variables: () -> Map<String, String>,
    private val onResult: (ExecutionResult) -> Unit,
) {
    private val _running = MutableStateFlow(emptySet<String>())

    /** IDs of macros whose actions are running right now. */
    val running: StateFlow<Set<String>> = _running.asStateFlow()

    /** [data] describes the event, e.g. "percent" for a battery trigger. */
    fun onTrigger(trigger: TriggerConfig, data: Map<String, String> = emptyMap()) {
        val triggerValues = data.mapKeys { (key, _) -> "trigger.$key" }
        macros()
            .filter { it.enabled && trigger in it.triggers }
            .forEach { dispatch(it, triggerValues) }
    }

    /** Runs the actions now, as a user test run: triggers, constraints and the enabled switch are ignored. */
    fun runNow(macro: Macro) = start(macro, emptyMap())

    private fun dispatch(macro: Macro, triggerValues: Map<String, String>) {
        if (!evaluator.allSatisfied(macro.constraints.map { it.resolve(triggerValues) })) {
            onResult(ExecutionResult.ConstraintsNotMet(macro.id))
            return
        }
        start(macro, triggerValues)
    }

    private fun start(macro: Macro, triggerValues: Map<String, String>) {
        if (!markRunning(macro.id)) {
            onResult(ExecutionResult.AlreadyRunning(macro.id))
            return
        }
        scope.launch {
            try {
                val failure = runActions(macro.id, macro.actions, triggerValues)
                onResult(failure ?: ExecutionResult.Completed(macro.id))
            } finally {
                _running.update { it - macro.id }
            }
        }
    }

    private fun markRunning(id: String): Boolean {
        while (true) {
            val current = _running.value
            if (id in current) return false
            if (_running.compareAndSet(current, current + id)) return true
        }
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
                    chooseBranch(action, triggerValues)
                } else {
                    execute(action, triggerValues)
                    emptyList()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ExecutionResult.Failed(macroId, action.type, e.message ?: e.javaClass.simpleName)
            }
            runActions(macroId, branch, triggerValues)?.let { return it }
        }
        return null
    }

    // A condition the app cannot check throws: guessing "false" would run the Else actions.
    private fun chooseBranch(action: ActionConfig, triggerValues: Map<String, String>): List<ActionConfig> {
        val condition = requireNotNull(action.condition) { "Missing condition" }
        return if (evaluator.isSatisfied(condition.resolve(triggerValues))) action.then else action.otherwise
    }

    private suspend fun execute(action: ActionConfig, triggerValues: Map<String, String>) {
        val executor = requireNotNull(executors[action.type]) { "Unknown action type" }
        executor.execute(action.copy(params = action.params.substitute(variables() + triggerValues)))
    }

    private fun ConstraintConfig.resolve(triggerValues: Map<String, String>) =
        copy(params = params.substitute(variables() + triggerValues))
}
