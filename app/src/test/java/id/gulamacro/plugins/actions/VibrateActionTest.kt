package id.gulamacro.plugins.actions

import android.media.AudioAttributes
import id.gulamacro.core.model.ActionConfig
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class VibrateActionTest {

    private val calls = mutableListOf<Pair<Long, Int>>()
    private val action = VibrateAction { millis, usage -> calls += millis to usage }

    @Test
    fun `vibrates as an alarm, so turned off touch vibration does not block it`() = runTest {
        action.execute(ActionConfig("vibrate", mapOf("millis" to "500")))

        assertEquals(listOf(500L to AudioAttributes.USAGE_ALARM), calls)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `rejects a vibration longer than five seconds`() = runTest {
        action.execute(ActionConfig("vibrate", mapOf("millis" to "5001")))
    }
}
