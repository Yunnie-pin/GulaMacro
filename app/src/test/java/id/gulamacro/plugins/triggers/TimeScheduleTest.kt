package id.gulamacro.plugins.triggers

import java.time.DayOfWeek
import java.time.DayOfWeek.MONDAY
import java.time.LocalDateTime
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class TimeScheduleTest {

    private val everyDay = DayOfWeek.entries.toSet()

    // 2026-12-18 is a Friday.
    private val fridayMorning = LocalDateTime.of(2026, 12, 18, 6, 0)

    @Test
    fun `fires later today when the time has not passed`() {
        assertEquals(
            LocalDateTime.of(2026, 12, 18, 7, 30),
            nextFireTime(fridayMorning, LocalTime.of(7, 30), everyDay),
        )
    }

    @Test
    fun `fires tomorrow when the time has passed`() {
        assertEquals(
            LocalDateTime.of(2026, 12, 19, 5, 0),
            nextFireTime(fridayMorning, LocalTime.of(5, 0), everyDay),
        )
    }

    @Test
    fun `the current minute counts as passed`() {
        assertEquals(
            LocalDateTime.of(2026, 12, 19, 6, 0),
            nextFireTime(fridayMorning, LocalTime.of(6, 0), everyDay),
        )
    }

    @Test
    fun `skips to the next allowed day`() {
        assertEquals(
            LocalDateTime.of(2026, 12, 21, 7, 30),
            nextFireTime(fridayMorning, LocalTime.of(7, 30), setOf(MONDAY)),
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun `requires at least one day`() {
        nextFireTime(fridayMorning, LocalTime.of(7, 30), emptySet())
    }
}
