package id.gulamacro.core.engine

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
    private val onResult: (ExecutionResult) -> Unit,
) {
    private val _running = MutableStateFlow(emptySet<String>())

    /** IDs of macros whose actions are running right now. */
    val running: StateFlow<Set<String>> = _running.asStateFlow()

    fun onTrigger(trigger: TriggerConfig) {
        macros()
            .filter { it.enabled && trigger in it.triggers }
            .forEach(::dispatch)
    }

    /** Runs the actions now, as a user test run: triggers, constraints and the enabled switch are ignored. */
    fun runNow(macro: Macro) = start(macro)

    private fun dispatch(macro: Macro) {
        if (!evaluator.allSatisfied(macro.constraints)) {
            onResult(ExecutionResult.ConstraintsNotMet(macro.id))
            return
        }
        start(macro)
    }

    private fun start(macro: Macro) {
        if (!markRunning(macro.id)) {
            onResult(ExecutionResult.AlreadyRunning(macro.id))
            return
        }
        scope.launch {
            try {
                onResult(runActions(macro))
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

    private suspend fun runActions(macro: Macro): ExecutionResult {
        for (action in macro.actions) {
            val executor = executors[action.type]
                ?: return ExecutionResult.Failed(macro.id, action.type, "Unknown action type")
            try {
                executor.execute(action)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                return ExecutionResult.Failed(macro.id, action.type, e.message ?: e.javaClass.simpleName)
            }
        }
        return ExecutionResult.Completed(macro.id)
    }
}
