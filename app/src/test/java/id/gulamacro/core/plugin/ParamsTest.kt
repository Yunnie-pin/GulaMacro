package id.gulamacro.core.plugin

import java.time.DayOfWeek.FRIDAY
import java.time.DayOfWeek.MONDAY
import java.time.DayOfWeek
import java.time.LocalTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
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

    @Test
    fun `reads one pair per line`() {
        assertEquals(listOf("A" to "1:2", "B" to ""), mapOf("h" to " A : 1:2\n\nB:").requirePairs("h", ':'))
        assertEquals(emptyList<Pair<String, String>>(), emptyMap<String, String>().requirePairs("h", ':'))
    }

    @Test
    fun `rejects a line without a name`() {
        listOf("text", ": value").forEach { text ->
            assertThrows(text, IllegalArgumentException::class.java) { mapOf("h" to text).requirePairs("h", ':') }
        }
    }

    @Test
    fun `parses a place copied from a map app`() {
        assertEquals(Place(-6.2088, 106.8456), mapOf("place" to "-6.2088, 106.8456").requirePlace("place"))
    }

    @Test
    fun `rejects places that are incomplete or off the map`() {
        listOf("-6.2", "1,2,3", "91,0", "0,181", "a,b").forEach { text ->
            assertThrows(text, IllegalArgumentException::class.java) { mapOf("place" to text).requirePlace("place") }
        }
    }
}
