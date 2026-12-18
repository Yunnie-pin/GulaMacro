package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TriggerRegistryTest {

    private val wifi = FakeTriggerProvider("wifi")
    private val screen = FakeTriggerProvider("screen", needsForegroundService = true)
    private val fired = mutableListOf<Pair<TriggerConfig, Map<String, String>>>()
    private val registry = TriggerRegistry(listOf(wifi, screen).associateBy { it.type }) { config, data -> fired += config to data }

    private val wifiOn = TriggerConfig("wifi", mapOf("state" to "connected"))
    private val wifiOff = TriggerConfig("wifi", mapOf("state" to "disconnected"))

    private fun macro(vararg triggers: TriggerConfig, enabled: Boolean = true) =
        Macro("id", "name", enabled, triggers.toList(), actions = listOf(ActionConfig("notify")))

    @Test
    fun `starts only providers used by enabled macros`() {
        registry.sync(listOf(macro(wifiOn), macro(TriggerConfig("screen"), enabled = false)))

        assertEquals(listOf("start"), wifi.calls)
        assertEquals(emptyList<String>(), screen.calls)
        assertEquals(setOf(wifiOn), wifi.configs)
    }

    @Test
    fun `merges identical configs from several macros`() {
        registry.sync(listOf(macro(wifiOn), macro(wifiOn, wifiOff)))

        assertEquals(setOf(wifiOn, wifiOff), wifi.configs)
    }

    @Test
    fun `does not restart a provider when its configs are unchanged`() {
        registry.sync(listOf(macro(wifiOn)))
        registry.sync(listOf(macro(wifiOn)))

        assertEquals(listOf("start"), wifi.calls)
    }

    @Test
    fun `restart starts only the running providers again`() {
        registry.sync(listOf(macro(wifiOn)))
        registry.restart()

        assertEquals(listOf("start", "stop", "start"), wifi.calls)
        assertEquals(setOf(wifiOn), wifi.configs)
        assertEquals(emptyList<String>(), screen.calls)
    }

    @Test
    fun `restarts a provider when its configs change`() {
        registry.sync(listOf(macro(wifiOn)))
        registry.sync(listOf(macro(wifiOff)))

        assertEquals(listOf("start", "stop", "start"), wifi.calls)
        assertEquals(setOf(wifiOff), wifi.configs)
    }

    @Test
    fun `stops a provider once no enabled macro needs it`() {
        registry.sync(listOf(macro(wifiOn)))
        registry.sync(listOf(macro(wifiOn, enabled = false)))

        assertEquals(listOf("start", "stop"), wifi.calls)
    }

    @Test
    fun `ignores trigger types without a provider`() {
        registry.sync(listOf(macro(TriggerConfig("unknown"), wifiOn)))

        assertEquals(listOf("start"), wifi.calls)
    }

    @Test
    fun `forwards fired triggers with their data`() {
        registry.sync(listOf(macro(wifiOn)))

        wifi.fire(wifiOn, mapOf("state" to "connected"))

        assertEquals(listOf(wifiOn to mapOf("state" to "connected")), fired)
    }

    @Test
    fun `needs no foreground service while nothing runs`() {
        assertFalse(registry.needsForegroundService)
    }

    @Test
    fun `needs no foreground service when active providers do not`() {
        registry.sync(listOf(macro(wifiOn)))

        assertFalse(registry.needsForegroundService)
    }

    @Test
    fun `needs a foreground service while such a provider is active`() {
        registry.sync(listOf(macro(wifiOn), macro(TriggerConfig("screen"))))

        assertTrue(registry.needsForegroundService)
    }

    @Test
    fun `releases the foreground service once that provider stops`() {
        registry.sync(listOf(macro(TriggerConfig("screen"))))
        registry.sync(emptyList())

        assertFalse(registry.needsForegroundService)
    }
}
