package id.gulamacro.ui.catalog

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class PluginCatalogTest {

    @Test
    fun `offers the if block and every plugin registered in AppGraph`() {
        assertEquals(
            setOf(
                "time", "interval", "boot", "battery_level", "charging", "screen", "bluetooth", "wifi",
                "wifi_network", "bluetooth_device", "location", "notification", "app_opened",
            ),
            PluginCatalog.ofKind(PluginKind.TRIGGER).map { it.type }.toSet(),
        )
        assertEquals(
            setOf("time_range", "day_of_week", "battery_level", "charging_state", "variable"),
            PluginCatalog.ofKind(PluginKind.CONSTRAINT).map { it.type }.toSet(),
        )
        assertEquals(
            setOf(
                "if", "notify", "vibrate", "play_sound", "ringer_mode", "launch_app", "flashlight", "brightness", "delay",
                "set_variable", "increment_variable", "read_status", "http_request", "start_activity", "send_broadcast", "global_action",
                "tap_text",
            ),
            PluginCatalog.ofKind(PluginKind.ACTION).map { it.type }.toSet(),
        )
    }

    @Test
    fun `types are unique within a kind`() {
        PluginKind.entries.forEach { kind ->
            val types = PluginCatalog.ofKind(kind).map { it.type }
            assertEquals(types.distinct(), types)
        }
    }

    @Test
    fun `icons are unique within a kind`() {
        PluginKind.entries.forEach { kind ->
            val icons = PluginCatalog.ofKind(kind).map { it.icon }
            assertEquals(icons.distinct(), icons)
        }
    }

    @Test
    fun `names the part of a macro that cannot be used`() {
        val fine = Macro(
            id = "m",
            name = "Fine",
            triggers = listOf(TriggerConfig("charging", mapOf("state" to "connected"))),
            actions = listOf(ActionConfig("play_sound")),
        )
        assertEquals(null, PluginCatalog.problemIn(fine))

        val badParams = ActionConfig("vibrate", mapOf("millis" to "long"))
        val block = ActionConfig(ActionConfig.IF, condition = ConstraintConfig("day_of_week"), then = listOf(badParams))
        assertEquals("vibrate", PluginCatalog.problemIn(fine.copy(actions = listOf(block))))
        assertEquals("teleport", PluginCatalog.problemIn(fine.copy(triggers = listOf(TriggerConfig("teleport")))))
        assertEquals("if", PluginCatalog.problemIn(fine.copy(actions = listOf(ActionConfig(ActionConfig.IF)))))
    }

    @Test
    fun `no requirements without enabled macros`() {
        assertEquals(emptySet<Requirement>(), PluginCatalog.requirementsOf(listOf(macro(enabled = false)), emptySet(), brand = null))
    }

    @Test
    fun `a disabled macro run by hand needs only its action permissions`() {
        assertEquals(
            setOf(Requirement.DO_NOT_DISTURB),
            PluginCatalog.requirementsOf(listOf(macro(enabled = false)), manualIds = setOf("m"), brand = null),
        )
    }

    @Test
    fun `collects requirements of enabled macros plus battery`() {
        assertEquals(
            setOf(Requirement.EXACT_ALARM, Requirement.DO_NOT_DISTURB, Requirement.BATTERY_OPTIMIZATION),
            PluginCatalog.requirementsOf(listOf(macro(enabled = true)), emptySet(), brand = null),
        )
    }

    @Test
    fun `opening apps needs a second permission on Xiaomi only`() {
        val opens = listOf(macro(enabled = true).copy(actions = listOf(ActionConfig("start_activity"))))

        assertEquals(true, Requirement.BACKGROUND_WINDOWS in PluginCatalog.requirementsOf(opens, emptySet(), OemBrand.XIAOMI))
        assertEquals(false, Requirement.BACKGROUND_WINDOWS in PluginCatalog.requirementsOf(opens, emptySet(), OemBrand.SAMSUNG))
        assertEquals(
            false,
            Requirement.BACKGROUND_WINDOWS in PluginCatalog.requirementsOf(listOf(macro(enabled = true)), emptySet(), OemBrand.XIAOMI),
        )
    }

    @Test
    fun `finds requirements inside if branches`() {
        val branch = ActionConfig(ActionConfig.IF, otherwise = listOf(ActionConfig("brightness")))

        assertEquals(
            setOf(Requirement.EXACT_ALARM, Requirement.WRITE_SETTINGS, Requirement.BATTERY_OPTIMIZATION),
            PluginCatalog.requirementsOf(listOf(macro(enabled = true).copy(actions = listOf(branch))), emptySet(), brand = null),
        )
    }

    private fun macro(enabled: Boolean) = Macro(
        id = "m",
        name = "m",
        enabled = enabled,
        triggers = listOf(TriggerConfig("time", mapOf("time" to "07:00"))),
        constraints = listOf(ConstraintConfig("day_of_week")),
        actions = listOf(ActionConfig("ringer_mode", mapOf("mode" to "silent")), ActionConfig("delay")),
    )
}
