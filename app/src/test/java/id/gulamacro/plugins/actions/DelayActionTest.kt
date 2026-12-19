package id.gulamacro.plugins.actions

import id.gulamacro.core.engine.StayAwake
import id.gulamacro.core.model.ActionConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// currentTime and friends are still marked experimental in kotlinx-coroutines-test.
@OptIn(ExperimentalCoroutinesApi::class)
class DelayActionTest {

    private var isAwake = false
    private val awake = StayAwake(turnOn = { isAwake = true }, turnOff = { isAwake = false }).apply { hold() }
    private val alarms = mutableListOf<Pair<Int, Long>>()
    private var slept = 0L
    private val running = mutableListOf<Boolean>()

    private fun TestScope.action() =
        DelayAction(awake, now = { currentTime + slept }, onRunning = running::add) { id, millis -> alarms += id to millis }

    private fun config(millis: Long) = ActionConfig("delay", mapOf("millis" to "$millis"))

    @Test
    fun `waits for the given time`() = runTest {
        action().execute(config(1500))

        assertEquals(1500L, currentTime)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a negative delay`() = runTest {
        action().execute(config(-1))
    }

    @Test
    fun `a short delay keeps the phone awake and needs no alarm`() = runTest {
        val action = action()
        launch { action.execute(config(5 * MINUTE)) }
        runCurrent()

        assertTrue(isAwake)
        assertEquals(emptyList<Pair<Int, Long>>(), alarms)
    }

    @Test
    fun `a delay reports while it runs, unless it is over in a moment`() = runTest {
        val action = action()
        action.execute(config(9_999))
        assertEquals(emptyList<Boolean>(), running)

        launch { action.execute(config(10_000)) }
        runCurrent()
        assertEquals(listOf(true), running)

        advanceUntilIdle()
        assertEquals(listOf(true, false), running)
    }

    @Test
    fun `a long delay ends on time although its alarm is late`() = runTest {
        val action = action()
        val run = launch { action.execute(config(30 * MINUTE)) }
        runCurrent()
        assertFalse(isAwake)
        assertEquals(25 * MINUTE, alarms.single().second)

        slept = 28 * MINUTE
        action.onAlarm(alarms.single().first)
        assertTrue(isAwake)
        runCurrent()
        assertFalse(run.isCompleted)

        advanceUntilIdle()
        assertTrue(run.isCompleted)
        assertEquals(30 * MINUTE, currentTime + slept)
    }

    @Test
    fun `a long delay also ends without its alarm, and a late alarm does nothing`() = runTest {
        val action = action()
        action.execute(config(30 * MINUTE))
        assertEquals(30 * MINUTE, currentTime)
        assertTrue(isAwake)

        action.onAlarm(alarms.single().first)
        awake.release()
        assertFalse(isAwake)
    }

    @Test
    fun `an alarm ends only its own wait`() = runTest {
        awake.hold()
        val action = action()
        val first = launch { action.execute(config(30 * MINUTE)) }
        val second = launch { action.execute(config(40 * MINUTE)) }
        runCurrent()

        slept = 40 * MINUTE
        action.onAlarm(alarms.first { (_, millis) -> millis == 35 * MINUTE }.first)
        runCurrent()

        assertFalse(first.isCompleted)
        assertTrue(second.isCompleted)
    }

    private companion object {
        const val MINUTE = 60_000L
    }
}
