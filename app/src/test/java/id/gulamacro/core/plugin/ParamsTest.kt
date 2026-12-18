package id.gulamacro.core.plugin

import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Test

class ParamsTest {

    @Test
    fun `reads an int inside its range`() {
        assertEquals(42, mapOf("n" to "42").requireInt("n", 0..100))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects an int outside its range`() {
        mapOf("n" to "101").requireInt("n", 0..100)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a missing value`() {
        emptyMap<String, String>().requireString("title")
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a value outside the allowed options`() {
        mapOf("mode" to "loud").requireOneOf("mode", setOf("normal", "silent"))
    }

    @Test
    fun `parses a time`() {
        assertEquals(LocalTime.of(7, 30), mapOf("time" to "07:30").requireTime("time"))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a malformed time`() {
        mapOf("time" to "7.30").requireTime("time")
    }

    @Test
    fun `parses days case-insensitively`() {
        assertEquals(setOf(MONDAY, FRIDAY), mapOf("days" to "mon, FRI").days())
    }

    @Test
    fun `missing days means every day`() {
        assertEquals(DayOfWeek.entries.toSet(), emptyMap<String, String>().days())
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects an unknown day`() {
        mapOf("days" to "MONDAY").days()
    }
}
