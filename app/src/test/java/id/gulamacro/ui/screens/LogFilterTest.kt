package id.gulamacro.ui.screens

import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.data.LogEntry
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import org.junit.Assert.assertEquals
import org.junit.Test

class LogFilterTest {

    private val zone = ZoneId.of("Asia/Jakarta")

    private fun at(day: Int, hour: Int, result: ExecutionResult) =
        LogEntry(ZonedDateTime.of(2026, 12, day, hour, 0, 0, 0, zone).toInstant().toEpochMilli(), result)

    private val failed = at(19, 1, ExecutionResult.Failed("a", "notify", "no"))
    private val completed = at(18, 23, ExecutionResult.Completed("a"))
    private val other = at(18, 22, ExecutionResult.Failed("b", "notify", "no"))
    private val all = listOf(failed, completed, other)

    @Test
    fun `filters by macro and by failure, alone and together`() {
        assertEquals(all, all.matching(macroId = null, failedOnly = false))
        assertEquals(listOf(failed, completed), all.matching(macroId = "a", failedOnly = false))
        assertEquals(listOf(failed, other), all.matching(macroId = null, failedOnly = true))
        assertEquals(listOf(failed), all.matching(macroId = "a", failedOnly = true))
    }

    @Test
    fun `groups by the phone's own day, newest first`() {
        assertEquals(
            listOf(LocalDate.of(2026, 12, 19) to listOf(failed), LocalDate.of(2026, 12, 18) to listOf(completed, other)),
            all.byDay(zone).toList(),
        )
    }
}
