package id.gulamacro.core.engine

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StayAwakeTest {

    @Test
    fun `the phone may sleep only after everyone let go`() {
        var isAwake = false
        val awake = StayAwake(turnOn = { isAwake = true }, turnOff = { isAwake = false })

        awake.hold()
        awake.hold()
        awake.release()
        assertTrue(isAwake)

        awake.release()
        assertFalse(isAwake)
    }
}
