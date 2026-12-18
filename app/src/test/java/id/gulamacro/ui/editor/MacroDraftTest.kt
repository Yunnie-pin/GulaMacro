package id.gulamacro.ui.editor

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.ui.catalog.PluginKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MacroDraftTest {

    @Test
    fun `an unchanged draft saves the same macro`() {
        val macro = Macro(
            id = "m1",
            name = "Night",
            enabled = false,
            triggers = listOf(TriggerConfig("charging", mapOf("state" to "connected"))),
            constraints = listOf(ConstraintConfig("time_range", mapOf("from" to "22:00", "to" to "06:00"))),
            actions = listOf(ActionConfig("ringer_mode", mapOf("mode" to "silent"))),
        )

        assertEquals(macro, MacroDraft(macro).toMacro())
    }

    @Test
    fun `a new draft is enabled and needs a name, a trigger and an action`() {
        val draft = MacroDraft(null)
        assertTrue(draft.isNew)
        assertFalse(draft.canSave)

        draft.name = "  Morning  "
        draft.entries.getValue(PluginKind.TRIGGER).add(Entry("boot", emptyMap()))
        assertFalse(draft.canSave)

        draft.entries.getValue(PluginKind.ACTION).add(Entry("play_sound", emptyMap()))
        assertTrue(draft.canSave)

        val macro = draft.toMacro()
        assertEquals("Morning", macro.name)
        assertTrue(macro.enabled)
    }
}
