package id.gulamacro.ui.catalog

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.data.MacroText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PrivateValuesTest {

    private val request = ActionConfig(
        "http_request",
        mapOf("method" to "POST", "url" to "https://example.com/secret", "headers" to "X-Token: secret", "body" to "secret \"{trigger.ssid}\""),
    )
    private val macro = Macro(
        id = "m1",
        name = "Home",
        triggers = listOf(
            TriggerConfig("wifi_network", mapOf("ssid" to "secret network", "state" to "connected")),
            TriggerConfig("location", mapOf("place" to "-6.2,106.8", "radius" to "200", "state" to "enter")),
            TriggerConfig("bluetooth_device", mapOf("device" to "secret network", "state" to "connected")),
        ),
        actions = listOf(
            ActionConfig(
                ActionConfig.IF,
                condition = ConstraintConfig("time_range", mapOf("from" to "22:00", "to" to "06:00")),
                then = listOf(request),
                otherwise = listOf(ActionConfig("launch_app", mapOf("package" to "com.example.app"))),
            ),
        ),
        category = "secret category",
        tags = listOf("secret"),
    )

    @Test
    fun `nothing private is left in the text, the rest is`() {
        val text = MacroText.write(PrivateValues(macro).masked)

        assertFalse(text, "secret" in text || "106.8" in text)
        listOf("22:00", "com.example.app", "\"radius\": \"200\"", "POST").forEach { assertTrue(it, it in text) }
    }

    @Test
    fun `hides its values in other texts too, the longest first`() {
        val devices = listOf("Car", "Car radio").map { TriggerConfig("bluetooth_device", mapOf("device" to it, "state" to "connected")) }

        assertEquals("PRIVATE2 and PRIVATE1", PrivateValues(macro.copy(triggers = devices, actions = emptyList())).hide("Car radio and Car"))
        assertEquals("Car", PrivateValues(macro.copy(triggers = emptyList(), actions = emptyList())).hide("Car"))
    }

    @Test
    fun `an unchanged answer gives the macro back`() {
        val values = PrivateValues(macro)

        val answer = values.restore(MacroText.read(MacroText.write(values.masked)))

        assertEquals(macro.triggers, answer.triggers)
        assertEquals(macro.actions, answer.actions)
    }

    @Test
    fun `an answer is checked with its real values`() {
        val values = PrivateValues(macro)
        val text = MacroText.write(values.masked)

        assertNull(problemInAnswer(text, values::restore))
        assertTrue("location" in problemInAnswer(text).orEmpty())
    }

    @Test
    fun `more than nine values are told apart, and unknown ones stay`() {
        val devices = (1..12).map { TriggerConfig("bluetooth_device", mapOf("device" to "d$it", "state" to "connected")) }
        val values = PrivateValues(macro.copy(triggers = devices))

        assertEquals(devices, values.restore(values.masked).triggers)
        val unknown = listOf(TriggerConfig("bluetooth_device", mapOf("device" to "PRIVATE99")))
        assertEquals(unknown, values.restore(macro.copy(triggers = unknown)).triggers)
    }
}
