package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ScreenActionsTest {

    private val clicked = mutableListOf<String>()

    private inner class Item(
        private val name: String,
        override val labels: List<String> = listOf(name),
        override val visible: Boolean = true,
        override val enabled: Boolean = true,
        override val clickable: Boolean = false,
        private val accepts: Boolean = true,
        private val inside: List<Item> = emptyList(),
    ) : ScreenItem {
        override val packageName = "com.chat"
        override val children get() = inside.asSequence()
        override fun click(): Boolean {
            clicked += name
            return accepts
        }
    }

    private fun screen(vararg items: Item) = Item("root", labels = emptyList(), inside = items.toList())

    private fun tap(screen: ScreenItem?, text: String = "Send", app: String = "com.chat") = runBlocking {
        TapTextAction { screen }.execute(ActionConfig("tap_text", mapOf("package" to app, "text" to text)))
    }

    private fun assertFails(block: () -> Unit) {
        assertThrows(IllegalStateException::class.java, block)
    }

    @Test
    fun `taps the first item with exactly this text`() {
        tap(
            screen(
                Item("Send later", clickable = true),
                Item("first", labels = listOf("Send"), clickable = true),
                Item("second", labels = listOf("Send"), clickable = true),
            ),
        )
        assertEquals(listOf("first"), clicked)
    }

    @Test
    fun `taps the button around a text`() {
        tap(screen(Item("button", labels = emptyList(), clickable = true, inside = listOf(Item("Send")))))
        assertEquals(listOf("button"), clicked)
    }

    @Test
    fun `skips hidden, disabled and unclickable items`() {
        val hidden = Item("Send", visible = false, clickable = true)
        val disabled = Item("Send", enabled = false, clickable = true)
        val disabledButton = Item("b", enabled = false, clickable = true, inside = listOf(Item("Send")))

        assertFails { tap(screen(hidden, disabled, disabledButton, Item("Send"))) }
        assertEquals(emptyList<String>(), clicked)
    }

    @Test
    fun `fails when another app or nothing is in front`() {
        val screen = screen(Item("Send", clickable = true))

        assertFails { tap(screen, app = "com.mail") }
        assertFails { tap(null) }
        assertEquals(emptyList<String>(), clicked)
    }

    @Test
    fun `fails when the app refuses the tap`() {
        assertFails { tap(screen(Item("Send", clickable = true, accepts = false))) }
    }

    @Test
    fun `a button the phone refuses or does not know fails`() {
        fun press(button: String, accepts: Boolean) = runBlocking {
            GlobalAction { accepts }.execute(ActionConfig("global_action", mapOf("button" to button)))
        }
        press("home", accepts = true)
        assertFails { press("home", accepts = false) }
        assertThrows(IllegalArgumentException::class.java) { press("volume", accepts = true) }
    }
}
