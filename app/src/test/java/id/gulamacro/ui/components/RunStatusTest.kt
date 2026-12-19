package id.gulamacro.ui.components

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunStatusTest {

    private val now = ZonedDateTime.of(2026, 12, 18, 0, 30, 0, 0, ZoneId.of("Asia/Jakarta"))

    private fun brief(time: ZonedDateTime) = briefTime(time.toInstant().toEpochMilli(), Locale.UK, now)

    @Test
    fun `today shows only the time, in the phone's time zone`() {
        assertEquals("00:05", brief(now.withMinute(5)))
    }

    @Test
    fun `another day also shows the date`() {
        val text = brief(now.minusHours(1))

        assertTrue(text, text.startsWith("17/12/") && text.endsWith("23:30"))
    }
}
