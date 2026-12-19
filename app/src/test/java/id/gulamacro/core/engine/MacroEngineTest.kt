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
    private val message = TriggerConfig("message")
    private val actionLog = mutableListOf<String>()
    private val results = mutableListOf<ExecutionResult>()
    private val details = mutableListOf<RunDetails>()
    private val starts = mutableListOf<Pair<String, String?>>()
    private var clock = 0L
    private val gate = FakeConstraintChecker("gate", satisfied = true)
    private val variables = mutableMapOf<String, String>()
    private var isAwake = false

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
        variables = { variables },
        queuedTriggers = setOf(message.type),
        awake = StayAwake(turnOn = { isAwake = true }, turnOff = { isAwake = false }),
        now = { clock },
        onStart = { macroId, trigger -> starts += macroId to trigger },
        onResult = { result, run ->
            results += result
            details += run
        },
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
        assertEquals(listOf(ExecutionResult.ConstraintsNotMet("m1", "gate")), results)
        assertEquals(listOf(RunDetails("charging")), details)
        assertEquals(emptyList<Pair<String, String?>>(), starts)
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
    fun `the phone stays awake from the event until the last waiting run ends`() = runTest {
        val seen = mutableListOf<Boolean>()
        val look = FakeActionExecutor("a", actionLog) { seen += isAwake }
        val engine = engine(listOf(macro(trigger = message, actions = listOf("a", "missing"))), listOf(look))

        repeat(2) { engine.onTrigger(message) }
        // A receiver returns before the actions start, and Android lets the phone sleep right after that.
        assertEquals(true, isAwake)
        advanceUntilIdle()

        assertEquals(listOf(true, true), seen)
        assertEquals(false, isAwake)
    }

    @Test
    fun `events of a queued trigger wait for the run and are handled in order`() = runTest {
        val release = CompletableDeferred<Unit>()
        val texts = mutableListOf<String?>()
        val slow = FakeActionExecutor("a", actionLog) {
            release.await()
            texts += it.params["text"]
        }
        val macro = macro(trigger = message).copy(actions = listOf(ActionConfig("a", mapOf("text" to "{trigger.text}"))))
        val engine = engine(listOf(macro), listOf(slow))

        listOf("one", "two", "three").forEach { engine.onTrigger(message, mapOf("text" to it)) }
        release.complete(Unit)
        advanceUntilIdle()

        assertEquals(listOf<String?>("one", "two", "three"), texts)
        assertEquals(List(3) { ExecutionResult.Completed("m1") }, results)
        assertEquals(emptySet<String>(), engine.running.value)
    }

    @Test
    fun `a full queue skips further events`() = runTest {
        val engine = engine(listOf(macro(trigger = message, actions = listOf("a"))))

        repeat(MacroEngine.MAX_WAITING + 2) { engine.onTrigger(message) }
        advanceUntilIdle()

        assertEquals(MacroEngine.MAX_WAITING + 1, actionLog.size)
        assertEquals(1, results.count { it is ExecutionResult.AlreadyRunning })
    }

    @Test
    fun `waiting events are dropped once the macro is turned off`() = runTest {
        val macros = mutableListOf(macro(trigger = message, actions = listOf("a")))
        val turnOff = FakeActionExecutor("a", actionLog) { macros[0] = macros[0].copy(enabled = false) }
        val engine = engine(macros, listOf(turnOff))

        repeat(3) { engine.onTrigger(message) }
        advanceUntilIdle()

        assertEquals(listOf("a"), actionLog)
        assertEquals(emptySet<String>(), engine.running.value)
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

    private fun ifGate(then: List<ActionConfig>, otherwise: List<ActionConfig> = emptyList()) =
        ActionConfig(ActionConfig.IF, condition = ConstraintConfig("gate"), then = then, otherwise = otherwise)

    @Test
    fun `if runs only the branch its condition selects, then continues`() = runTest {
        val choice = ifGate(then = listOf(ActionConfig("a")), otherwise = listOf(ActionConfig("b")))
        val macro = macro().copy(actions = listOf(choice, ActionConfig("b")))

        engine(emptyList()).runNow(macro)
        advanceUntilIdle()
        assertEquals(listOf("a", "b"), actionLog)

        actionLog.clear()
        gate.satisfied = false
        engine(emptyList()).runNow(macro)
        advanceUntilIdle()
        assertEquals(listOf("b", "b"), actionLog)
    }

    @Test
    fun `if blocks can be nested`() = runTest {
        val inner = ifGate(then = listOf(ActionConfig("b")))
        val macro = macro().copy(actions = listOf(ifGate(then = listOf(ActionConfig("a"), inner))))

        engine(emptyList()).runNow(macro)
        advanceUntilIdle()

        assertEquals(listOf("a", "b"), actionLog)
        assertEquals(listOf(ExecutionResult.Completed("m1")), results)
    }

    @Test
    fun `a failure inside a branch stops the whole macro`() = runTest {
        val macro = macro().copy(actions = listOf(ifGate(then = listOf(ActionConfig("missing"))), ActionConfig("a")))

        engine(emptyList()).runNow(macro)
        advanceUntilIdle()

        assertEquals(emptyList<String>(), actionLog)
        assertEquals(listOf(ExecutionResult.Failed("m1", "missing", "Unknown action type")), results)
    }

    @Test
    fun `an if that cannot be checked fails instead of running else`() = runTest {
        val unknown = ActionConfig(
            ActionConfig.IF,
            condition = ConstraintConfig("unknown"),
            otherwise = listOf(ActionConfig("a")),
        )

        engine(emptyList()).runNow(macro().copy(actions = listOf(unknown)))
        advanceUntilIdle()

        assertEquals(emptyList<String>(), actionLog)
        assertEquals(listOf(ExecutionResult.Failed("m1", "if", "Unknown condition type 'unknown'")), results)
    }

    @Test
    fun `params use trigger data and the latest variable values`() = runTest {
        variables["count"] = "1"
        val seen = mutableListOf<String?>()
        val show = FakeActionExecutor("a", actionLog) {
            seen += it.params["text"]
            variables["count"] = "2"
        }
        val action = ActionConfig("a", mapOf("text" to "{count} at {trigger.percent}%"))

        engine(listOf(macro().copy(actions = listOf(action, action))), listOf(show))
            .onTrigger(charging, mapOf("percent" to "80"))
        advanceUntilIdle()

        assertEquals(listOf<String?>("1 at 80%", "2 at 80%"), seen)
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

    @Test
    fun `a run reports what started it, how long it took and its steps`() = runTest {
        val block = ActionConfig(ActionConfig.IF, condition = ConstraintConfig("gate"), then = listOf(ActionConfig("b")))
        val macro = macro().copy(actions = listOf(ActionConfig("a"), block, ActionConfig("a")))
        val slow = FakeActionExecutor("b", actionLog) { clock += 1_200 }
        val engine = engine(listOf(macro), listOf(FakeActionExecutor("a", actionLog), slow))

        engine.onTrigger(charging, mapOf("secret" to "text"))
        advanceUntilIdle()
        engine.runNow(macro)
        advanceUntilIdle()

        val steps = listOf(RunStep("a"), RunStep("if", conditionMet = true), RunStep("b", depth = 1), RunStep("a"))
        assertEquals(listOf(RunDetails("charging", 1_200, steps), RunDetails(null, 1_200, steps)), details)
        assertEquals(listOf("m1" to "charging", "m1" to null), starts)
    }

    @Test
    fun `the steps of a failed run end with the one that failed`() = runTest {
        val failing = FakeActionExecutor("a", actionLog) { error("boom") }
        engine(listOf(macro(actions = listOf("a", "b"))), listOf(failing, FakeActionExecutor("b", actionLog))).onTrigger(charging)
        advanceUntilIdle()

        assertEquals(listOf(RunStep("a")), details.single().steps)
    }

    @Test
    fun `the last run tells how each step ended, up to the failure`() = runTest {
        val block = ActionConfig(ActionConfig.IF, condition = ConstraintConfig("gate"), then = listOf(ActionConfig("b")))
        val macro = macro().copy(actions = listOf(ActionConfig("a"), block, ActionConfig("a")))
        val failing = FakeActionExecutor("b", actionLog) { error("boom") }
        val engine = engine(listOf(macro), listOf(FakeActionExecutor("a", actionLog), failing))

        // The second run starts afresh instead of adding to the first.
        repeat(2) {
            engine.onTrigger(charging)
            advanceUntilIdle()
        }

        val outcomes = listOf(StepOutcome.Done, StepOutcome.Branched(conditionMet = true), StepOutcome.Failed("boom"))
        assertEquals(mapOf("m1" to LastRun(macro.actions, outcomes)), engine.lastRuns.value)
    }
}
