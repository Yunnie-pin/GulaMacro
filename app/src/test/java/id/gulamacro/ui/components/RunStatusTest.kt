package id.gulamacro.ui.components

import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class RunStatusTest {

    private val now = ZonedDateTime.of(2026, 12, 18, 0, 30, 0, 0, ZoneId.of("Asia/Jakarta"))

    private fun brief(time: ZonedDateTime) = briefTime(time.toInstant().toEpochMilli(), Locale.UK, "yesterday %1\$s", now)

    @Test
    fun `today shows only the time, in the phone's time zone`() {
        assertEquals("00:05", brief(now.withMinute(5)))
    }

    @Test
    fun `yesterday is a word, also less than a day ago`() {
        assertEquals("yesterday 23:30", brief(now.minusHours(1)))
    }

    @Test
    fun `an older day shows only the date`() {
        assertEquals("16 Dec 2026", brief(now.minusDays(2)))
    }
}
