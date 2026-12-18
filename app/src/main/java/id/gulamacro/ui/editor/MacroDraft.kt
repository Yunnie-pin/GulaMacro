package id.gulamacro.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.ui.catalog.PluginKind
import java.util.UUID
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

data class Entry(val type: String, val params: Map<String, String>)

/** Editable copy of a macro; nothing is stored until [toMacro] is saved. */
class MacroDraft private constructor(existing: Macro?, val isNew: Boolean) {
    constructor(existing: Macro?) : this(existing, isNew = existing == null)

    val id: String = existing?.id ?: UUID.randomUUID().toString()
    private val enabled = existing?.enabled ?: true

    var name by mutableStateOf(existing?.name.orEmpty())

    val entries: Map<PluginKind, SnapshotStateList<Entry>> = mapOf(
        PluginKind.TRIGGER to stateListOf(existing?.triggers.orEmpty().map { Entry(it.type, it.params) }),
        PluginKind.CONSTRAINT to stateListOf(existing?.constraints.orEmpty().map { Entry(it.type, it.params) }),
        PluginKind.ACTION to stateListOf(existing?.actions.orEmpty().map { Entry(it.type, it.params) }),
    )

    val canSave: Boolean
        get() = name.isNotBlank() &&
            entries.getValue(PluginKind.TRIGGER).isNotEmpty() &&
            entries.getValue(PluginKind.ACTION).isNotEmpty()

    fun toMacro() = snapshot(name.trim())

    /** The draft exactly as typed, for surviving rotation and process death. */
    fun saveState(): String = Json.encodeToString(SavedDraft.serializer(), SavedDraft(snapshot(name), isNew))

    private fun snapshot(name: String) = Macro(
        id = id,
        name = name,
        enabled = enabled,
        triggers = entries.getValue(PluginKind.TRIGGER).map { TriggerConfig(it.type, it.params) },
        constraints = entries.getValue(PluginKind.CONSTRAINT).map { ConstraintConfig(it.type, it.params) },
        actions = entries.getValue(PluginKind.ACTION).map { ActionConfig(it.type, it.params) },
    )

    private fun stateListOf(items: List<Entry>) = mutableStateListOf<Entry>().apply { addAll(items) }

    companion object {
        /** A new draft prefilled from [macro], such as a template. */
        fun copyOf(macro: Macro) = MacroDraft(macro.copy(id = UUID.randomUUID().toString()), isNew = true)

        fun restore(state: String): MacroDraft {
            val saved = Json.decodeFromString(SavedDraft.serializer(), state)
            return MacroDraft(saved.macro, saved.isNew)
        }

        val Saver = Saver<MacroDraft, String>(save = { it.saveState() }, restore = ::restore)
    }
}

@Serializable
private class SavedDraft(val macro: Macro, val isNew: Boolean)
