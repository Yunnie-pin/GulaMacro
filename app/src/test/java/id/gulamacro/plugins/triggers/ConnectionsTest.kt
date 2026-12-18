package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.plugins.cleanSsid
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConnectionsTest {

    @Test
    fun `a new connection is reported once and its name is known when it is lost`() {
        val connections = NamedConnections(existing = emptySet<Int>())

        assertTrue(connections.seen(1, "Home"))
        assertFalse(connections.seen(1, "Home"))
        assertEquals("Home", connections.lost(1))
        assertNull(connections.lost(1))
    }

    @Test
    fun `a connection from before the start is not new, but losing it counts`() {
        val connections = NamedConnections(existing = setOf(1))

        assertFalse(connections.seen(1, "Home"))
        assertEquals("Home", connections.lost(1))
    }

    @Test
    fun `a device keeps its name when turning Bluetooth off hides it`() {
        val names = DeviceNames(known = mapOf("A" to "Paired"))

        assertEquals("Paired", names.resolve("A", current = null))
        assertEquals("Headset", names.resolve("B", current = "Headset"))
        assertEquals("Headset", names.resolve("B", current = null))
        assertNull(names.resolve("C", current = null))
    }

    @Test
    fun `a renamed device is known by its new name`() {
        val names = DeviceNames(known = mapOf("A" to "Old"))

        names.resolve("A", current = "New")
        assertEquals("New", names.resolve("A", current = null))
    }

    @Test
    fun `network names lose their quotes and hidden ones are unknown`() {
        assertEquals("Home", cleanSsid("\"Home\""))
        assertNull(cleanSsid("<unknown ssid>"))
        assertNull(cleanSsid("\"\""))
        assertNull(cleanSsid(null))
    }

    @Test
    fun `only configs with the same name and state match, stray spaces aside`() {
        val home = TriggerConfig("wifi_network", mapOf("ssid" to "Home ", "state" to "connected"))
        val office = TriggerConfig("wifi_network", mapOf("ssid" to "Office", "state" to "connected"))
        val leaving = TriggerConfig("wifi_network", mapOf("ssid" to "Home", "state" to "disconnected"))

        assertEquals(listOf(home), setOf(home, office, leaving).matching(mapOf("ssid" to "Home", "state" to "connected")))
    }
}
