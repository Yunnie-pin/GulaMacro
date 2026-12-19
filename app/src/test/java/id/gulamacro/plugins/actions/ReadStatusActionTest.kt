package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.plugins.PhoneStatus
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ReadStatusActionTest {

    private val status = PhoneStatus(
        ramUsed = 3L shl 30,
        ramTotal = 4L shl 30,
        storageFree = 23_900_000_000,
        storageTotal = 128_000_000_000,
        batteryPercent = 81,
        batteryCelsius = 34,
        heat = 0,
    )
    private val saved = mutableMapOf<String, String>()

    private fun action(status: PhoneStatus) = ReadStatusAction({ status }, { "all fine" }, saved::put)

    @Test
    fun `saves the text and a number for each part`() = runTest {
        action(status).execute(ActionConfig("read_status", mapOf("name" to "hp")))

        assertEquals(
            mapOf(
                "hp" to "all fine",
                "hp_ram" to "75",
                "hp_storage" to "23",
                "hp_battery" to "81",
                "hp_temperature" to "34",
                "hp_heat" to "0",
            ),
            saved,
        )
        assertEquals(ReadStatusAction.variableNames("hp"), saved.keys.toList())
    }

    @Test
    fun `an unknown heat is empty instead of a wrong or old number`() = runTest {
        action(status.copy(heat = null)).execute(ActionConfig("read_status", mapOf("name" to "hp")))

        assertEquals("", saved["hp_heat"])
    }

    @Test
    fun `needs a variable name`() {
        assertThrows(IllegalArgumentException::class.java) {
            runTest { action(status).execute(ActionConfig("read_status")) }
        }
    }
}
