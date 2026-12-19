package id.gulamacro.plugins.triggers

import id.gulamacro.core.engine.StayAwake
import id.gulamacro.core.model.TriggerConfig
import java.time.Duration
import java.time.LocalDateTime
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// currentTime and friends are still marked experimental in kotlinx-coroutines-test.
@OptIn(ExperimentalCoroutinesApi::class)
class TimeTriggerTest {

    private val config = TriggerConfig("time", mapOf("time" to "21:00"))
    private val noon = LocalDateTime.of(2026, 12, 19, 12, 0)
    private val today = noon.withHour(21)
    private val tomorrow = today.plusDays(1)

    private var slept = Duration.ZERO
    private var isAwake = false
    private var isWaiting = false
    private var alarm: Pair<LocalDateTime, LocalDateTime>? = null
    private val fired = mutableListOf<LocalDateTime>()

    private fun TestScope.now() = noon + slept + Duration.ofMillis(currentTime)

    private fun TestScope.started(earlyMinutes: Long) = TimeTrigger(
        type = "time",
        nextTime = ::nextSetTime,
        scope = this,
        awake = StayAwake(turnOn = { isAwake = true }, turnOff = { isAwake = false }),
        onWaiting = { isWaiting = it },
        earlyBy = Duration.ofMinutes(earlyMinutes),
        setAlarm = { _, due, wakeAt -> alarm = due to wakeAt },
        cancelAlarm = { alarm = null },
        now = { now() },
    ).also { trigger -> trigger.start(setOf(config)) { _, _ -> fired += now() } }

    private fun TestScope.sleepUntil(time: LocalDateTime) {
        slept += Duration.between(now(), time)
    }

    @Test
    fun `fires with its alarm and sets the next one`() = runTest {
        val trigger = started(earlyMinutes = 0)
        assertEquals(today to today, alarm)

        sleepUntil(today)
        trigger.onAlarm(config, today)

        assertEquals(listOf(today), fired)
        assertEquals(tomorrow to tomorrow, alarm)
        assertEquals(false, isAwake)
    }

    @Test
    fun `an early alarm waits awake and fires on time`() = runTest {
        val trigger = started(earlyMinutes = 5)
        assertEquals(today to today.minusMinutes(5), alarm)

        sleepUntil(today.minusMinutes(2))
        trigger.onAlarm(config, today)
        assertEquals(true, isAwake)
        runCurrent()
        assertEquals(true, isWaiting)
        assertEquals(emptyList<LocalDateTime>(), fired)
        assertEquals("backup", today to today, alarm)

        advanceTimeBy(Duration.ofMinutes(3).toMillis())
        assertEquals(listOf(today), fired.map { it.withNano(0) })
        assertEquals(tomorrow to tomorrow.minusMinutes(5), alarm)
        assertEquals(false, isWaiting)
        assertEquals(false, isAwake)
    }

    @Test
    fun `the backup alarm does not fire a second time`() = runTest {
        val trigger = started(earlyMinutes = 5)
        sleepUntil(today.minusMinutes(2))
        trigger.onAlarm(config, today)
        advanceTimeBy(Duration.ofMinutes(3).toMillis())

        trigger.onAlarm(config, today)

        assertEquals(1, fired.size)
    }

    @Test
    fun `an alarm that started the app fires although the next day is already set`() = runTest {
        sleepUntil(today.plusSeconds(1))
        val trigger = started(earlyMinutes = 5)
        assertEquals(tomorrow, alarm?.first)

        trigger.onAlarm(config, today)

        assertEquals(1, fired.size)
    }

    @Test
    fun `starting shortly before the time waits awake at once`() = runTest {
        sleepUntil(today.minusMinutes(1))
        started(earlyMinutes = 5)
        assertEquals(true, isAwake)

        advanceTimeBy(Duration.ofMinutes(2).toMillis())
        assertEquals(1, fired.size)
    }

    @Test
    fun `stopping ends the wait`() = runTest {
        sleepUntil(today.minusMinutes(1))
        val trigger = started(earlyMinutes = 5)
        trigger.stop()
        advanceTimeBy(Duration.ofMinutes(2).toMillis())

        assertEquals(emptyList<LocalDateTime>(), fired)
        assertEquals(null, alarm)
        assertEquals(false, isAwake)
    }
}
