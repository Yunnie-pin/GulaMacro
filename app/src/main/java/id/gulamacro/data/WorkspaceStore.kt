package id.gulamacro.data

import id.gulamacro.core.model.Macro
import java.io.File
import java.util.UUID
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

@Serializable
data class Workspace(val id: String, val name: String, val paused: Boolean = false)

/** The workspaces besides Main. Main always exists, so it has no entry: its id is null. [open] is the one on screen. */
@Serializable
data class Workspaces(
    val others: List<Workspace> = emptyList(),
    val mainPaused: Boolean = false,
    val open: String? = null,
) {
    fun find(id: String?): Workspace? = others.firstOrNull { it.id == id }

    fun isPaused(id: String?): Boolean = find(id)?.paused ?: mainPaused

    /** A macro whose workspace is unknown belongs to Main, so that it never disappears from view. */
    fun idOf(macro: Macro): String? = find(macro.workspace)?.id

    /** The macros that may start by themselves. */
    fun active(macros: List<Macro>): List<Macro> = macros.filterNot { isPaused(idOf(it)) }

    /** The macros of the open workspace. A search without matches there shows those of the others, so none looks deleted. */
    fun listed(macros: List<Macro>, searching: Boolean): ListedMacros {
        val here = macros.filter { idOf(it) == find(open)?.id }
        val elsewhere = searching && here.isEmpty() && macros.isNotEmpty()
        return ListedMacros(if (elsewhere) macros else here, elsewhere)
    }
}

/** [elsewhere] is true when [macros] belong to workspaces that are not open. */
data class ListedMacros(val macros: List<Macro>, val elsewhere: Boolean)

class WorkspaceStore(private val file: File) {

    private val state = MutableStateFlow(load())
    val workspaces: StateFlow<Workspaces> = state.asStateFlow()

    /** Creates a workspace and opens it. */
    fun create(name: String) = update {
        val added = Workspace(UUID.randomUUID().toString(), name)
        it.copy(others = it.others + added, open = added.id)
    }

    fun open(id: String?) = update { it.copy(open = id) }

    fun rename(id: String, name: String) = change(id) { it.copy(name = name) }

    fun setPaused(id: String?, paused: Boolean) =
        if (id == null) update { it.copy(mainPaused = paused) } else change(id) { it.copy(paused = paused) }

    /** Opens Main afterwards. Move the macros first, see [MacroRepository.moveToMain]. */
    fun delete(id: String) = update { it.copy(others = it.others.filterNot { other -> other.id == id }, open = null) }

    private fun change(id: String, transform: (Workspace) -> Workspace) = update {
        it.copy(others = it.others.map { other -> if (other.id == id) transform(other) else other })
    }

    @Synchronized
    private fun update(transform: (Workspaces) -> Workspaces) {
        val updated = transform(state.value)
        file.writeTextAtomically(StorageJson.encodeToString(Workspaces.serializer(), updated))
        state.value = updated
    }

    // An unreadable file puts every macro in Main, also those that were paused, so Main starts paused.
    private fun load(): Workspaces {
        if (!file.exists()) return Workspaces()
        return try {
            StorageJson.decodeFromString(Workspaces.serializer(), file.readText())
        } catch (e: IllegalArgumentException) {
            file.copyTo(File(file.parentFile, "${file.name}.corrupt"), overwrite = true)
            Workspaces(mainPaused = true)
        }
    }
}
