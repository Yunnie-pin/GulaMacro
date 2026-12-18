package id.gulamacro.core.engine

import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.ActionExecutor
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

class MacroEngine(
    private val scope: CoroutineScope,
    private val macros: () -> List<Macro>,
    private val evaluator: ConstraintEvaluator,
    private val executors: Map<String, ActionExecutor>,
    private val onResult: (ExecutionResult) -> Unit,
) {
    private val running: MutableSet<String> = ConcurrentHashMap.newKeySet()

    fun onTrigger(trigger: TriggerConfig) {
        macros()
            .filter { it.enabled && trigger in it.triggers }
            .forEach(::dispatch)
    }

    private fun dispatch(macro: Macro) {
        if (!evaluator.allSatisfied(macro.constraints)) {
            onResult(ExecutionResult.ConstraintsNotMet(macro.id))
            return
        }
        if (!running.add(macro.id)) {
            onResult(ExecutionResult.AlreadyRunning(macro.id))
            return
        }
        scope.launch {
            try {
                onResult(runActions(macro))
            } finally {
                running.remove(macro.id)
            }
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
