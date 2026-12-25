package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class NotificationTriggerTest {

    private val fired = mutableListOf<Pair<TriggerConfig, Map<String, String>>>()
    private var now = 0L
    private val trigger = NotificationTrigger(now = { now }, appLabel = { "Label of $it" })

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
    fun `any excluded text keeps a notification out, ignoring case, in title or text`() {
        start("contains" to "bank", "excludes" to "otp, verification code,")
        trigger.onPosted("1", "com.sms", "Bank", "Your OTP is 1")
        trigger.onPosted("2", "com.sms", "Bank Verification Code", "1")
        assertEquals(0, fired.size)

        trigger.onPosted("3", "com.sms", "Bank", "You received a transfer")
        assertEquals(1, fired.size)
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
        now += NotificationTrigger.REPOST_MILLIS
        trigger.onPosted("k", "com.chat", "Budi", "Hello")

        assertEquals(2, fired.size)
    }

    @Test
    fun `a notification that is removed and shown again at once does not fire again`() {
        start()
        trigger.onPosted("k", "com.chat", "Budi", "Hello")
        now += 60_000
        trigger.onRemoved("k")
        trigger.onPosted("k", "com.chat", "Budi", "Hello")

        assertEquals(1, fired.size)
    }

    @Test
    fun `the same content shown twice at once fires once, other content fires too`() {
        start()
        trigger.onPosted("1", "com.chat", "Budi", "Hello")
        trigger.onPosted("2", "com.chat", "Budi", "Hello")
        trigger.onPosted("3", "com.chat", "Ani", "Hello")

        assertEquals(listOf("Budi", "Ani"), fired.map { (_, data) -> data["title"] })
    }

    @Test
    fun `a new message with the same text fires, showing an old one again does not`() {
        start()
        trigger.onPosted("k", "com.chat", "Budi", "Test", sentAt = 1_000)
        trigger.onPosted("k", "com.chat", "Budi", "Test", sentAt = 2_000)
        assertEquals(2, fired.size)

        trigger.onPosted("k", "com.chat", "Budi", "Test", sentAt = 2_000)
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
