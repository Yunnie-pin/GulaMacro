package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTriggerTest {

    private val fired = mutableListOf<Pair<TriggerConfig, Map<String, String>>>()
    private val trigger = NotificationTrigger(appLabel = { "Label of $it" })

    private fun start(vararg params: Pair<String, String>): TriggerConfig {
        val config = TriggerConfig("notification", mapOf(*params))
        trigger.start(setOf(config)) { fired, data -> this.fired += fired to data }
        return config
    }

    @Test
    fun `without params any notification fires, with its details`() {
        val config = start()
        trigger.onPosted("k", "com.chat", "Budi", "Hello")

        assertEquals(
            listOf(config to mapOf("app" to "Label of com.chat", "title" to "Budi", "text" to "Hello")),
            fired,
        )
    }

    @Test
    fun `app and text must both match, ignoring case, in title or text`() {
        start("package" to "com.chat", "contains" to "budi")
        trigger.onPosted("1", "com.mail", "Budi", "Hello")
        trigger.onPosted("2", "com.chat", "Ani", "Hello")
        assertEquals(0, fired.size)

        trigger.onPosted("3", "com.chat", "BUDI", "Hello")
        trigger.onPosted("4", "com.chat", "Group", "Where is Budi?")
        assertEquals(2, fired.size)
    }

    @Test
    fun `a refresh with the same content does not fire again, new content does`() {
        start()
        trigger.onPosted("k", "com.chat", "Budi", "Hello")
        trigger.onPosted("k", "com.chat", "Budi", "Hello")
        assertEquals(1, fired.size)

        trigger.onPosted("k", "com.chat", "Budi", "Are you there?")
        assertEquals(2, fired.size)
    }

    @Test
    fun `the same content fires again after the notification was dismissed`() {
        start()
        trigger.onPosted("k", "com.chat", "Budi", "Hello")
        trigger.onRemoved("k")
        trigger.onPosted("k", "com.chat", "Budi", "Hello")

        assertEquals(2, fired.size)
    }

    @Test
    fun `nothing fires after stop`() {
        start()
        trigger.stop()
        trigger.onPosted("k", "com.chat", "Budi", "Hello")

        assertEquals(0, fired.size)
    }
}
