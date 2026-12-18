package id.gulamacro.plugins.triggers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AreaCrossingTest {

    private val crossing = AreaCrossing(radius = 200)

    @Test
    fun `the first reading is a baseline, inside or outside`() {
        assertNull(crossing.update(distance = 50f, accuracy = 20f))
        assertNull(AreaCrossing(200).update(distance = 5000f, accuracy = 20f))
    }

    @Test
    fun `reports entering and leaving once each`() {
        crossing.update(5000f, 20f)

        assertEquals("enter", crossing.update(100f, 20f))
        assertNull(crossing.update(50f, 20f))
        assertEquals("exit", crossing.update(900f, 20f))
        assertNull(crossing.update(2000f, 20f))
    }

    @Test
    fun `an unclear reading changes nothing`() {
        crossing.update(50f, 20f)

        assertNull("may still be inside", crossing.update(250f, 100f))
        assertNull("too vague to trust", crossing.update(150f, 3000f))
        assertEquals("exit", crossing.update(400f, 100f))
        assertNull("too vague to be an arrival", crossing.update(150f, 3000f))
    }
}
