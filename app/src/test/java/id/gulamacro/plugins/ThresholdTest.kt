package id.gulamacro.plugins

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ThresholdTest {

    private val below20 = PercentThreshold.from(mapOf("op" to "below", "percent" to "20"))

    @Test
    fun `below and above are strict`() {
        val above80 = PercentThreshold.from(mapOf("op" to "above", "percent" to "80"))

        assertTrue(below20.matches(19))
        assertFalse(below20.matches(20))
        assertTrue(above80.matches(81))
        assertFalse(above80.matches(80))
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects an unknown operator`() {
        PercentThreshold.from(mapOf("op" to "equals", "percent" to "20"))
    }

    @Test
    fun `the first reading is only a baseline`() {
        assertFalse(ThresholdCrossing(below20).update(10))
    }

    @Test
    fun `fires once when crossing, again only after recovering`() {
        val crossing = ThresholdCrossing(below20)

        val fired = listOf(50, 25, 19, 15, 30, 18).map(crossing::update)

        assertEquals(listOf(false, false, true, false, false, true), fired)
    }
}
