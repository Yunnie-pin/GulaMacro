package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class AppOpenedTriggerTest {

    private val fired = mutableListOf<Map<String, String>>()
    private val trigger = AppOpenedTrigger { "Label of $it" }

    private fun start(vararg states: String) = trigger.start(
        states.map { TriggerConfig("app_opened", mapOf("package" to "com.chat", "state" to it)) }.toSet(),
    ) { _, data -> fired += data }

    private fun event(state: String) = mapOf("app" to "Label of com.chat", "state" to state)

    @Test
    fun `fires when the app comes to the front and when another one replaces it`() {
        start("opened", "closed")
        trigger.onFront("com.home")
        trigger.onFront("com.chat")
        assertEquals(listOf(event("opened")), fired)

        trigger.onFront("com.home")
        assertEquals(listOf(event("opened"), event("closed")), fired)
    }

    @Test
    fun `another screen of the same app does not fire again`() {
        start("opened")
        trigger.onFront("com.chat")
        trigger.onFront("com.chat")

        assertEquals(1, fired.size)
    }

    @Test
    fun `only the chosen state fires`() {
        start("closed")
        trigger.onFront("com.chat")
        assertEquals(0, fired.size)

        trigger.onFront("com.home")
        assertEquals(listOf(event("closed")), fired)
    }

    @Test
    fun `an app that was already in front does not count as opened`() {
        trigger.onFront("com.chat")
        start("opened")
        trigger.onFront("com.chat")
        trigger.reset("com.chat")
        trigger.onFront("com.chat")

        assertEquals(0, fired.size)
    }

    @Test
    fun `nothing fires after a stop`() {
        start("opened")
        trigger.stop()
        trigger.onFront("com.chat")

        assertEquals(0, fired.size)
    }
}
