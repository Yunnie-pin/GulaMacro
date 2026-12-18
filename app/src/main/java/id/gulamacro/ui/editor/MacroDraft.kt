package id.gulamacro.ui.editor

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.ConstraintConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.ui.catalog.PluginKind
import java.util.UUID

data class Entry(val type: String, val params: Map<String, String>)

/** Editable copy of a macro; nothing is stored until [toMacro] is saved. */
class MacroDraft(existing: Macro?) {
    val id: String = existing?.id ?: UUID.randomUUID().toString()
    val isNew = existing == null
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

    fun toMacro() = Macro(
        id = id,
        name = name.trim(),
        enabled = enabled,
        triggers = entries.getValue(PluginKind.TRIGGER).map { TriggerConfig(it.type, it.params) },
        constraints = entries.getValue(PluginKind.CONSTRAINT).map { ConstraintConfig(it.type, it.params) },
        actions = entries.getValue(PluginKind.ACTION).map { ActionConfig(it.type, it.params) },
    )

    private fun stateListOf(items: List<Entry>) = mutableStateListOf<Entry>().apply { addAll(items) }
}
