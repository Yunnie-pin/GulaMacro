package id.gulamacro.data

import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** Global variables shared by all macros. Values are text; counters hold whole numbers. */
class VariableStore(private val file: File) {

    private val state = MutableStateFlow(load())
    val variables: StateFlow<Map<String, String>> = state.asStateFlow()

    @Synchronized
    fun set(name: String, value: String) = save(state.value + (name to value))

    /** Adds [by] to a counter; a variable that does not exist yet starts at 0. */
    @Synchronized
    fun increment(name: String, by: Long) {
        val current = requireNotNull((state.value[name] ?: "0").toLongOrNull()) { "Variable '$name' is not a whole number" }
        set(name, Math.addExact(current, by).toString())
    }

    /** Saves an edit from the user, who may also have renamed the variable from [oldName]. */
    @Synchronized
    fun replace(oldName: String?, name: String, value: String) =
        save((if (oldName == null) state.value else state.value - oldName) + (name to value))

    @Synchronized
    fun delete(name: String) = save(state.value - name)

    private fun save(updated: Map<String, String>) {
        if (updated == state.value) return
        file.writeTextAtomically(StorageJson.encodeToString(updated))
        state.value = updated
    }

    // Macros set their variables again as they run, so an unreadable file simply starts empty.
    private fun load(): Map<String, String> {
        if (!file.exists()) return emptyMap()
        return try {
            StorageJson.decodeFromString(file.readText())
        } catch (e: IllegalArgumentException) {
            emptyMap()
        }
    }
}
