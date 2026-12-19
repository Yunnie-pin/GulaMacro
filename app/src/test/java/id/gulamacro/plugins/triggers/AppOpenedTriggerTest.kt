package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

// advanceUntilIdle and friends are still marked experimental in kotlinx-coroutines-test.
@OptIn(ExperimentalCoroutinesApi::class)
class AppOpenedTriggerTest {

    private val fired = mutableListOf<Map<String, String>>()

    private fun TestScope.trigger() = AppOpenedTrigger(this) { "Label of $it" }

    private fun AppOpenedTrigger.startFor(vararg states: String) = start(
        states.map { TriggerConfig("app_opened", mapOf("package" to "com.chat", "state" to it)) }.toSet(),
    ) { _, data -> fired += data }

    private fun TestScope.show(trigger: AppOpenedTrigger, packageName: String) {
        trigger.onFront(packageName)
        advanceUntilIdle()
    }

    private fun event(state: String) = mapOf("app" to "Label of com.chat", "state" to state)

    @Test
    fun `fires when the app comes to the front and when another one replaces it`() = runTest {
        val trigger = trigger().apply { startFor("opened", "closed") }
        show(trigger, "com.home")
        show(trigger, "com.chat")
        assertEquals(listOf(event("opened")), fired)

        show(trigger, "com.home")
        assertEquals(listOf(event("opened"), event("closed")), fired)
    }

    @Test
    fun `an old app that reports again while the phone switches does not fire`() = runTest {
        val trigger = trigger().apply {
            startFor("opened", "closed")
            reset("com.chat")
        }
        listOf("com.home", "com.chat", "com.home").forEach {
            trigger.onFront(it)
            advanceTimeBy(100)
        }
        advanceUntilIdle()

        assertEquals(listOf(event("closed")), fired)
    }

    @Test
    fun `another screen of the same app does not fire again`() = runTest {
        val trigger = trigger().apply { startFor("opened") }
        show(trigger, "com.chat")
        show(trigger, "com.chat")

        assertEquals(1, fired.size)
    }

    @Test
    fun `only the chosen state fires`() = runTest {
        val trigger = trigger().apply { startFor("closed") }
        show(trigger, "com.chat")
        assertEquals(0, fired.size)

        show(trigger, "com.home")
        assertEquals(listOf(event("closed")), fired)
    }

    @Test
    fun `an app that was already in front does not count as opened`() = runTest {
        val trigger = trigger()
        show(trigger, "com.chat")
        trigger.startFor("opened")
        show(trigger, "com.chat")
        trigger.reset("com.chat")
        show(trigger, "com.chat")

        assertEquals(0, fired.size)
    }

    @Test
    fun `nothing fires after a stop`() = runTest {
        val trigger = trigger().apply { startFor("opened") }
        trigger.stop()
        show(trigger, "com.chat")

        assertEquals(0, fired.size)
    }
}
