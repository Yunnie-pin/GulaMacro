package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// advanceUntilIdle is still marked experimental in kotlinx-coroutines-test.
@OptIn(ExperimentalCoroutinesApi::class)
class MacroEngineTest {

    private val charging = TriggerConfig("charging", mapOf("state" to "connected"))
    private val actionLog = mutableListOf<String>()
    private val results = mutableListOf<ExecutionResult>()
    private val gate = FakeConstraintChecker("gate", satisfied = true)

    private fun macro(
        id: String = "m1",
        enabled: Boolean = true,
        trigger: TriggerConfig = charging,
        constraints: List<ConstraintConfig> = emptyList(),
        actions: List<String> = listOf("a", "b"),
    ) = Macro(id, id, enabled, listOf(trigger), constraints, actions.map { ActionConfig(it) })

    private fun TestScope.engine(
        macros: List<Macro>,
        executors: List<FakeActionExecutor> = listOf(
            FakeActionExecutor("a", actionLog),
            FakeActionExecutor("b", actionLog),
        ),
    ) = MacroEngine(
        scope = this,
        macros = { macros },
        evaluator = ConstraintEvaluator(mapOf(gate.type to gate)),
        executors = executors.associateBy { it.type },
        onResult = { results += it },
    )

    @Test
    fun `runs actions of a matching macro in order`() = runTest {
        engine(listOf(macro())).onTrigger(charging)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), actionLog)
        assertEquals(listOf(ExecutionResult.Completed("m1")), results)
    }

    @Test
    fun `ignores disabled macros and other triggers`() = runTest {
        val other = TriggerConfig("charging", mapOf("state" to "disconnected"))
        engine(listOf(macro(id = "off", enabled = false), macro(id = "other", trigger = other))).onTrigger(charging)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), actionLog)
        assertEquals(emptyList<ExecutionResult>(), results)
    }

    @Test
    fun `skips a macro whose constraints are not met`() = runTest {
        gate.satisfied = false
        engine(listOf(macro(constraints = listOf(ConstraintConfig("gate"))))).onTrigger(charging)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), actionLog)
        assertEquals(listOf(ExecutionResult.ConstraintsNotMet("m1")), results)
    }

    @Test
    fun `a failing action stops the macro and reports the failure`() = runTest {
        val failing = FakeActionExecutor("a", actionLog) { error("boom") }
        engine(listOf(macro()), listOf(failing, FakeActionExecutor("b", actionLog))).onTrigger(charging)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), actionLog)
        assertEquals(listOf(ExecutionResult.Failed("m1", "a", "boom")), results)
    }

    @Test
    fun `an unknown action type is reported as a failure`() = runTest {
        engine(listOf(macro(actions = listOf("a", "missing", "b")))).onTrigger(charging)
        advanceUntilIdle()

        assertEquals(listOf("a"), actionLog)
        assertEquals(listOf(ExecutionResult.Failed("m1", "missing", "Unknown action type")), results)
    }

    @Test
    fun `a macro that is still running is not started twice`() = runTest {
        val release = CompletableDeferred<Unit>()
        val slow = FakeActionExecutor("a", actionLog) { release.await() }
        val engine = engine(listOf(macro(actions = listOf("a"))), listOf(slow))

        engine.onTrigger(charging)
        advanceUntilIdle()
        engine.onTrigger(charging)
        release.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf("a"), actionLog)
        assertEquals(
            listOf(ExecutionResult.AlreadyRunning("m1"), ExecutionResult.Completed("m1")),
            results,
        )
    }

    @Test
    fun `a finished macro can run again`() = runTest {
        val engine = engine(listOf(macro(actions = listOf("a"))))

        engine.onTrigger(charging)
        advanceUntilIdle()
        engine.onTrigger(charging)
        advanceUntilIdle()

        assertEquals(listOf("a", "a"), actionLog)
    }

    @Test
    fun `running holds the macro while its actions run`() = runTest {
        val release = CompletableDeferred<Unit>()
        val slow = FakeActionExecutor("a", actionLog) { release.await() }
        val engine = engine(listOf(macro(actions = listOf("a"))), listOf(slow))

        engine.onTrigger(charging)
        advanceUntilIdle()
        assertEquals(setOf("m1"), engine.running.value)

        release.complete(Unit)
        advanceUntilIdle()
        assertEquals(emptySet<String>(), engine.running.value)
    }

    @Test
    fun `run now ignores the enabled switch and constraints`() = runTest {
        gate.satisfied = false
        val macro = macro(enabled = false, constraints = listOf(ConstraintConfig("gate")))

        engine(emptyList()).runNow(macro)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), actionLog)
        assertEquals(listOf(ExecutionResult.Completed("m1")), results)
    }
}
