package id.gulamacro.data

import id.gulamacro.core.model.Macro
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable

/** Macro IDs the user can run by hand. IDs of deleted macros may linger, so readers look them up in the macro list. */
@Serializable
data class QuickRun(
    val tiles: Map<Int, String> = emptyMap(),
    val shortcuts: List<String> = emptyList(),
) {
    val macroIds: Set<String> get() = tiles.values.toSet() + shortcuts

    fun tileMacro(slot: Int, macros: List<Macro>): Macro? = macros.firstOrNull { it.id == tiles[slot] }

    fun shortcutMacros(macros: List<Macro>): List<Macro> =
        shortcuts.mapNotNull { id -> macros.firstOrNull { it.id == id } }

    companion object {
        const val TILE_SLOTS = 3
        const val MAX_SHORTCUTS = 4
    }
}

class QuickRunStore(private val file: File) {

    private val state = MutableStateFlow(load())
    val quickRun: StateFlow<QuickRun> = state.asStateFlow()

    /** Assigns [macroId] to the tile in [slot]; null clears it. */
    @Synchronized
    fun setTile(slot: Int, macroId: String?) = save(
        state.value.run { copy(tiles = if (macroId == null) tiles - slot else tiles + (slot to macroId)) },
    )

    /** Adds or removes a shortcut. Deleted macros, those not in [macros], are dropped so they do not use up the limit. */
    @Synchronized
    fun setShortcut(macroId: String, enabled: Boolean, macros: List<Macro>) {
        val others = state.value.shortcutMacros(macros).map { it.id } - macroId
        val updated = if (enabled && others.size < QuickRun.MAX_SHORTCUTS) others + macroId else others
        save(state.value.copy(shortcuts = updated))
    }

    private fun save(updated: QuickRun) {
        file.writeTextAtomically(StorageJson.encodeToString(QuickRun.serializer(), updated))
        state.value = updated
    }

    // Assignments take seconds to redo, so an unreadable file simply starts over.
    private fun load(): QuickRun {
        if (!file.exists()) return QuickRun()
        return try {
            StorageJson.decodeFromString(QuickRun.serializer(), file.readText())
        } catch (e: IllegalArgumentException) {
            QuickRun()
        }
    }
}
