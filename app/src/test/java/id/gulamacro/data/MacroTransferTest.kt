package id.gulamacro.data

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Test

class MacroTransferTest {

    private val macro = Macro(
        id = "m1",
        name = "Night",
        enabled = true,
        category = "Sound",
        tags = listOf("night", "home"),
        workspace = "office",
        triggers = listOf(TriggerConfig("time", mapOf("time" to "22:00"))),
        constraints = listOf(ConstraintConfig("day_of_week", mapOf("days" to "MON,TUE"))),
        actions = listOf(ActionConfig("ringer_mode", mapOf("mode" to "silent"))),
    )

    @Test
    fun `an import is a disabled copy of the export with a new id`() {
        val imported = MacroTransfer.import(MacroTransfer.export(listOf(macro)), workspace = "here") { "new" }

        assertEquals(listOf(macro.copy(id = "new", enabled = false, workspace = "here")), imported)
    }

    @Test
    fun `an export does not mention workspaces`() {
        assertFalse("office" in MacroTransfer.export(listOf(macro)))
    }

    @Test
    fun `every imported macro gets its own id`() {
        var next = 0
        val imported = MacroTransfer.import(MacroTransfer.export(listOf(macro, macro)), workspace = null) { "id${next++}" }

        assertEquals(listOf("id0", "id1"), imported.map { it.id })
    }

    @Test
    fun `an unknown format is rejected`() {
        val future = MacroTransfer.export(listOf(macro)).replace("\"format\": 1", "\"format\": 99")

        assertThrows(IllegalArgumentException::class.java) { MacroTransfer.import(future, workspace = null) }
    }

    @Test
    fun `a file that is not an export is rejected`() {
        assertThrows(IllegalArgumentException::class.java) { MacroTransfer.import("""{"hello":"world"}""", workspace = null) }
        assertThrows(IllegalArgumentException::class.java) { MacroTransfer.import("not json", workspace = null) }
    }
}
