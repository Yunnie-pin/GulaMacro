package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DelayActionTest {

    @Test
    fun `waits for the given time`() = runTest {
        DelayAction().execute(ActionConfig("delay", mapOf("millis" to "1500")))

        assertEquals(1500L, currentTime)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a negative delay`() = runTest {
        DelayAction().execute(ActionConfig("delay", mapOf("millis" to "-1")))
    }
}
