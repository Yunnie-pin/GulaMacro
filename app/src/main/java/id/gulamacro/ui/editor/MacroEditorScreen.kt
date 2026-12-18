package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.data.MacroRepository
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.SectionHeader
import id.gulamacro.ui.components.configSummary
import id.gulamacro.ui.screens.SubScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** An entry being configured: a new one when [index] is null. */
private data class Editing(val kind: PluginKind, val spec: PluginSpec, val index: Int?, val params: Map<String, String>)

@Composable
fun MacroEditorScreen(repository: MacroRepository, engine: MacroEngine, macroId: String?, onClose: () -> Unit) {
    val draft = rememberSaveable(macroId, saver = MacroDraft.Saver) {
        MacroDraft(repository.macros.value.firstOrNull { it.id == macroId })
    }
    val running by engine.running.collectAsState()
    val scope = rememberCoroutineScope()
    var picking by remember { mutableStateOf<PluginKind?>(null) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    var confirmingDelete by remember { mutableStateOf(false) }

    fun persist(block: MacroRepository.() -> Unit) = scope.launch {
        withContext(Dispatchers.IO) { repository.block() }
        onClose()
    }

    SubScreen(
        title = stringResource(if (draft.isNew) R.string.new_macro else R.string.edit_macro),
        onBack = onClose,
        actions = {
            IconButton(
                onClick = { engine.runNow(draft.toMacro()) },
                enabled = draft.entries.getValue(PluginKind.ACTION).isNotEmpty() && draft.id !in running,
            ) {
                Icon(Icons.Filled.PlayArrow, stringResource(R.string.run_now))
            }
            if (!draft.isNew) {
                IconButton(onClick = { confirmingDelete = true }) {
                    Icon(Icons.Filled.Delete, stringResource(R.string.delete))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            OutlinedTextField(
                value = draft.name,
                onValueChange = { draft.name = it },
                label = { Text(stringResource(R.string.macro_name)) },
                singleLine = true,
                shape = MaterialTheme.shapes.small,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                ),
                modifier = Modifier.fillMaxWidth(),
            )
            PluginKind.entries.forEach { kind ->
                EntrySection(
                    kind = kind,
                    entries = draft.entries.getValue(kind),
                    onAdd = { picking = kind },
                    onEdit = { index, entry ->
                        val spec = PluginCatalog.find(kind, entry.type)
                        if (spec != null && spec.fields.isNotEmpty()) editing = Editing(kind, spec, index, entry.params)
                    },
                    onRemove = { index -> draft.entries.getValue(kind).removeAt(index) },
                )
            }
            GoldButton(
                text = stringResource(R.string.save),
                enabled = draft.canSave,
                onClick = { persist { save(draft.toMacro()) } },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }

    picking?.let { kind ->
        PluginPickerSheet(
            kind = kind,
            onDismiss = { picking = null },
            onPick = { spec ->
                picking = null
                if (spec.fields.isEmpty()) {
                    draft.entries.getValue(kind).add(Entry(spec.type, emptyMap()))
                } else {
                    editing = Editing(kind, spec, index = null, params = emptyMap())
                }
            },
        )
    }

    editing?.let { target ->
        ConfigDialog(
            spec = target.spec,
            initial = target.params,
            onDismiss = { editing = null },
            onConfirm = { params ->
                val list = draft.entries.getValue(target.kind)
                val entry = Entry(target.spec.type, params)
                if (target.index == null) list.add(entry) else list[target.index] = entry
                editing = null
            },
        )
    }

    if (confirmingDelete) {
        AlertDialog(
            onDismissRequest = { confirmingDelete = false },
            text = { Text(stringResource(R.string.delete_confirm)) },
            confirmButton = {
                TextButton(onClick = { persist { delete(draft.id) } }) { Text(stringResource(R.string.delete)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmingDelete = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun EntrySection(
    kind: PluginKind,
    entries: List<Entry>,
    onAdd: () -> Unit,
    onEdit: (Int, Entry) -> Unit,
    onRemove: (Int) -> Unit,
) {
    val (title, hint) = when (kind) {
        PluginKind.TRIGGER -> R.string.section_triggers to R.string.section_triggers_hint
        PluginKind.CONSTRAINT -> R.string.section_constraints to R.string.section_constraints_hint
        PluginKind.ACTION -> R.string.section_actions to R.string.section_actions_hint
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(title)) {
            TextButton(onClick = onAdd) { Text(stringResource(R.string.add)) }
        }
        Text(stringResource(hint), style = MaterialTheme.typography.bodySmall)
        entries.forEachIndexed { index, entry ->
            AccentCard(accent = MaterialTheme.colorScheme.primary, onClick = { onEdit(index, entry) }) {
                Text(
                    text = configSummary(kind, entry.type, entry.params),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                IconButton(onClick = { onRemove(index) }) {
                    Icon(Icons.Filled.Close, stringResource(R.string.remove))
                }
            }
        }
    }
}
