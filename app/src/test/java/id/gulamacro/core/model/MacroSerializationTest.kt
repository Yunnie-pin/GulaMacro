package id.gulamacro.core.model

import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Test

class MacroSerializationTest {

    @Test
    fun `macro survives a JSON round trip`() {
        val macro = Macro(
            id = "m1",
            name = "Silent at night",
            enabled = false,
            triggers = listOf(TriggerConfig("charging", mapOf("state" to "connected"))),
            constraints = listOf(ConstraintConfig("time_range", mapOf("from" to "22:00", "to" to "06:00"))),
            actions = listOf(ActionConfig("ringer_mode", mapOf("mode" to "silent")), ActionConfig("notify")),
        )

        assertEquals(macro, Json.decodeFromString<Macro>(Json.encodeToString(macro)))
    }

    @Test
    fun `optional fields fall back to defaults`() {
        val json = """{"id":"m1","name":"Minimal","triggers":[{"type":"boot"}],"actions":[{"type":"notify"}]}"""

        val macro = Json.decodeFromString<Macro>(json)

        assertEquals(true, macro.enabled)
        assertEquals(emptyList<ConstraintConfig>(), macro.constraints)
        assertEquals(emptyMap<String, String>(), macro.triggers.single().params)
    }
}
