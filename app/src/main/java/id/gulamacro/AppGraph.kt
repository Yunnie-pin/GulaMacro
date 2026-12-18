package id.gulamacro

import android.content.Context
import id.gulamacro.core.engine.ConstraintEvaluator
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.core.engine.TriggerRegistry
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.MacroRepository
import id.gulamacro.service.GulaService
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch

/** Manual dependency injection: builds and connects the app's long-lived objects once. */
class AppGraph(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    val macroRepository = MacroRepository(File(context.filesDir, "macros.json"))
    val executionLog = ExecutionLog(File(context.filesDir, "execution-log.json"))

    // No plugins exist yet, so no trigger can fire until they are registered here.
    private val engine = MacroEngine(
        scope = scope,
        macros = { macroRepository.macros.value },
        evaluator = ConstraintEvaluator(checkers = emptyMap()),
        executors = emptyMap(),
        onResult = { result -> scope.launch(Dispatchers.IO) { executionLog.append(result) } },
    )

    private val triggerRegistry = TriggerRegistry(providers = emptyMap(), onFire = engine::onTrigger)

    init {
        macroRepository.macros
            .onEach { macros ->
                triggerRegistry.sync(macros)
                GulaService.setRunning(context, triggerRegistry.needsForegroundService)
            }
            .launchIn(scope)
    }
}
