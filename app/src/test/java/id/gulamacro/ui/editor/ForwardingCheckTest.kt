package id.gulamacro.ui.editor

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class ForwardingCheckTest {

    private val forward = request("""{"content":"{json:trigger.text}"}""")

    private fun request(body: String) = ActionConfig("http_request", mapOf("method" to "POST", "url" to "https://example.com", "body" to body))

    private fun macro(vararg actions: ActionConfig, filter: Map<String, String> = emptyMap()) =
        Macro("m", "Macro", triggers = listOf(TriggerConfig("notification", filter)), actions = actions.toList())

    @Test
    fun `warns when any notification is sent, also from one app`() {
        assertEquals(true, macro(forward).sendsUnfilteredNotifications())
        assertEquals(true, macro(forward, filter = mapOf("package" to "com.sms", "contains" to " ")).sendsUnfilteredNotifications())
    }

    @Test
    fun `finds requests inside a branch and contents that take a detour through a variable`() {
        val branch = ActionConfig(ActionConfig.IF, condition = ConstraintConfig("charging_state"), otherwise = listOf(forward))
        assertEquals(true, macro(branch).sendsUnfilteredNotifications())

        val variable = ActionConfig("set_variable", mapOf("name" to "last", "value" to "{trigger.title}"))
        assertEquals(true, macro(variable, request("{last}")).sendsUnfilteredNotifications())
    }

    @Test
    fun `either text filter is enough`() {
        assertEquals(false, macro(forward, filter = mapOf("contains" to "parcel")).sendsUnfilteredNotifications())
        assertEquals(false, macro(forward, filter = mapOf("excludes" to "OTP")).sendsUnfilteredNotifications())
    }

    @Test
    fun `stays quiet when the contents do not leave the phone`() {
        assertEquals(false, macro(request("A message from {trigger.app}")).sendsUnfilteredNotifications())
        assertEquals(false, macro(ActionConfig("notify", mapOf("title" to "{trigger.text}"))).sendsUnfilteredNotifications())
    }
}
