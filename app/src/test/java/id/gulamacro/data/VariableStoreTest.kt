package id.gulamacro.data

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class VariableStoreTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "variables.json")

    @Test
    fun `variables are persisted and reloaded`() {
        VariableStore(file).apply {
            set("place", "home")
            set("place", "work")
            set("old", "x")
            delete("old")
        }

        assertEquals(mapOf("place" to "work"), VariableStore(file).variables.value)
    }

    @Test
    fun `renaming a variable does not leave the old one behind`() {
        val store = VariableStore(file)
        store.replace(oldName = null, name = "plase", value = "home")
        store.replace(oldName = "plase", name = "place", value = "home")

        assertEquals(mapOf("place" to "home"), store.variables.value)
    }

    @Test
    fun `a counter starts at zero and can go down`() {
        val store = VariableStore(file)
        store.increment("count", 5)
        store.increment("count", -7)

        assertEquals("-2", store.variables.value["count"])
    }

    @Test
    fun `text cannot be counted up`() {
        val store = VariableStore(file)
        store.set("place", "home")

        assertThrows(IllegalArgumentException::class.java) { store.increment("place", 1) }
        assertEquals("home", store.variables.value["place"])
    }

    @Test
    fun `an unreadable file starts empty`() {
        file.writeText("{broken")

        assertEquals(emptyMap<String, String>(), VariableStore(file).variables.value)
    }
}
