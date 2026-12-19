package id.gulamacro.data

import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.categoryName
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

class MacroRepository(private val file: File) {

    private val state = MutableStateFlow(load())
    val macros: StateFlow<List<Macro>> = state.asStateFlow()

    @Synchronized
    fun save(macro: Macro) = update { macros ->
        if (macros.any { it.id == macro.id }) {
            macros.map { if (it.id == macro.id) macro else it }
        } else {
            macros + macro
        }
    }

    /** Adds every macro in one write, so a failed import leaves nothing half added. */
    @Synchronized
    fun addAll(added: List<Macro>) = update { macros -> macros + added }

    @Synchronized
    fun delete(id: String) = update { macros -> macros.filterNot { it.id == id } }

    /** Renames a category in all its macros at once. An existing [to] merges the two. */
    @Synchronized
    fun renameCategory(from: String, to: String) = update { macros ->
        macros.map { if (it.categoryName.equals(from, ignoreCase = true)) it.copy(category = to) else it }
    }

    /** Empties a workspace before it is deleted. [turnOff] keeps macros that were paused there from starting in Main. */
    @Synchronized
    fun moveToMain(workspace: String, turnOff: Boolean) = update { macros ->
        macros.map { if (it.workspace == workspace) it.copy(workspace = null, enabled = it.enabled && !turnOff) else it }
    }

    private fun update(transform: (List<Macro>) -> List<Macro>) {
        val updated = transform(state.value)
        file.writeTextAtomically(StorageJson.encodeToString(updated))
        state.value = updated
    }

    // A corrupt file is kept aside instead of being overwritten, so the user's macros can still be recovered.
    private fun load(): List<Macro> {
        if (!file.exists()) return emptyList()
        return try {
            StorageJson.decodeFromString(file.readText())
        } catch (e: SerializationException) {
            backUpCorruptFile()
        } catch (e: IllegalArgumentException) {
            backUpCorruptFile()
        }
    }

    private fun backUpCorruptFile(): List<Macro> {
        file.copyTo(File(file.parentFile, "${file.name}.corrupt"), overwrite = true)
        return emptyList()
    }
}
