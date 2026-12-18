package id.gulamacro.ui.catalog

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationUnitTest {

    @Test
    fun `uses the largest unit that stays a whole number`() {
        assertEquals(DurationUnit.MILLISECONDS, DurationUnit.of(1_500))
        assertEquals(DurationUnit.SECONDS, DurationUnit.of(90_000))
        assertEquals(DurationUnit.MINUTES, DurationUnit.of(300_000))
    }
}
