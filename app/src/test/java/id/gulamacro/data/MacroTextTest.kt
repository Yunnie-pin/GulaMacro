package id.gulamacro.data

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.ui.catalog.PluginCatalog
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroTextTest {

    private val macro = Macro(
        id = "m1",
        name = "Night",
        enabled = false,
        category = "Sound",
        tags = listOf("night", "home"),
        workspace = "office",
        triggers = listOf(TriggerConfig("charging", mapOf("state" to "connected"))),
        actions = listOf(
            ActionConfig(
                ActionConfig.IF,
                condition = ConstraintConfig("charging_state", mapOf("state" to "charging")),
                then = listOf(ActionConfig("play_sound")),
            ),
        ),
    )

    @Test
    fun `copied text reads back as the same macro, without its id, switch or workspace`() {
        val text = MacroText.write(macro)

        assertFalse(text.contains("m1") || text.contains("enabled") || text.contains("office"))
        assertEquals(macro.copy(id = "", enabled = true, workspace = null), MacroText.read(text))
    }

    @Test
    fun `text around the macro is ignored`() {
        val message = "Try this one:\n```json\n${MacroText.write(macro)}\n```\nEnjoy!"

        assertEquals("Night", MacroText.read(message).name)
    }

    @Test
    fun `an export with one macro can be pasted, one with more cannot`() {
        assertEquals("Night", MacroText.read(MacroTransfer.export(listOf(macro))).name)
        assertThrows(IllegalArgumentException::class.java) {
            MacroText.read(MacroTransfer.export(listOf(macro, macro)))
        }
    }

    @Test
    fun `unreadable text is rejected`() {
        listOf("", "hello", "}{", "{broken", """{"name":"x"}""", """{"macros":[]}""", """{"macros":5}""").forEach { text ->
            assertThrows(text, IllegalArgumentException::class.java) { MacroText.read(text) }
        }
    }

    @Test
    fun `the documented example works and every plugin is documented`() {
        val doc = File("../docs/MACRO-FORMAT.md").readText()
        val example = doc.substringAfter("```json").substringBefore("```")

        assertEquals(null, PluginCatalog.problemIn(MacroText.read(example)))
        PluginCatalog.all.forEach { assertTrue(it.type, doc.contains("| `${it.type}` |")) }
    }

    @Test
    fun `every macro on the landing page can be pasted`() {
        val page = File("../site/index.html").readText()
        val examples = page.split("<code class=\"macro-text\">").drop(1).map { it.substringBefore("</code>") }

        assertTrue(examples.isNotEmpty())
        examples.forEach { assertEquals(it, null, PluginCatalog.problemIn(MacroText.read(it))) }
    }
}
