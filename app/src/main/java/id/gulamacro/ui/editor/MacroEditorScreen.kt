package id.gulamacro.ui.editor

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.LogEntry
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.VariableStore
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.catalog.isGranted
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.RequirementCard
import id.gulamacro.ui.components.SectionHeader
import id.gulamacro.ui.components.describe
import id.gulamacro.ui.screens.SubScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** A plugin being chosen; [onDone] receives the configured entry. */
private class Picking(val kind: PluginKind, val onDone: (Entry) -> Unit)

/** A plugin being configured, starting from [params]. */
private class Editing(val spec: PluginSpec, val params: Map<String, String>, val onDone: (Entry) -> Unit)

@Composable
fun MacroEditorScreen(
    repository: MacroRepository,
    variableStore: VariableStore,
    engine: MacroEngine,
    log: ExecutionLog,
    draftKey: Any,
    newDraft: () -> MacroDraft,
    resumeTick: Int,
    onClose: () -> Unit,
) {
    val draft = rememberSaveable(draftKey, saver = MacroDraft.Saver, init = newDraft)
    val running by engine.running.collectAsState()
    val scope = rememberCoroutineScope()
    val variables by variableStore.variables.collectAsState()
    var picking by remember { mutableStateOf<Picking?>(null) }
    var editing by remember { mutableStateOf<Editing?>(null) }
    var confirmingDelete by remember { mutableStateOf(false) }
    var confirmingDiscard by remember { mutableStateOf(false) }
    var testRun by remember { mutableStateOf<LogEntry?>(null) }
    val snackbar = remember { SnackbarHostState() }

    fun persist(block: MacroRepository.() -> Unit) = scope.launch {
        withContext(Dispatchers.IO) { repository.block() }
        onClose()
    }

    fun runNow() = scope.launch {
        val latest = { entries: List<LogEntry> -> entries.firstOrNull { it.result.macroId == draft.id } }
        val before = latest(log.entries.value)
        engine.runNow(draft.toMacro())
        testRun = log.entries.map(latest).first { it != before }
    }

    fun picked(target: Picking, spec: PluginSpec) {
        picking = null
        when {
            // An "if" has no params of its own: its condition is a constraint, picked next.
            spec.type == ActionConfig.IF ->
                picking = Picking(PluginKind.CONSTRAINT) { target.onDone(Entry(spec.type, emptyMap(), condition = it)) }
            spec.fields.isEmpty() -> target.onDone(Entry(spec.type, emptyMap()))
            else -> editing = Editing(spec, emptyMap(), target.onDone)
        }
    }

    val entryActions = EntryActions(
        pick = { kind, onDone -> picking = Picking(kind, onDone) },
        configure = { kind, entry, onDone ->
            val spec = PluginCatalog.find(kind, entry.type)
            if (spec != null && spec.fields.isNotEmpty()) editing = Editing(spec, entry.params, onDone)
        },
    )

    BackHandler(enabled = draft.isChanged) { confirmingDiscard = true }

    SubScreen(
        title = stringResource(if (draft.isNew) R.string.new_macro else R.string.edit_macro),
        onBack = { if (draft.isChanged) confirmingDiscard = true else onClose() },
        actions = {
            IconButton(
                onClick = { runNow() },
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
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            SaveBar(
                hint = draft.missing?.let { stringResource(it.hint) },
                onSave = { persist { save(draft.toMacro()) } },
            )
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
            if (draft.isNew && draft.isEmpty) PasteMacro(onPaste = draft::fill)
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
                EntrySection(kind, draft.entries.getValue(kind), entryActions)
            }
            if (draft.missing == null) {
                MissingRequirements(draft.toMacro(), resumeTick)
                CopyMacro(draft::toMacro)
                if (!draft.isNew) {
                    val copyName = stringResource(R.string.copy_name, draft.name.trim())
                    TextButton(
                        onClick = { persist { save(draft.toCopy(copyName)) } },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(stringResource(R.string.save_copy)) }
                }
            }
        }
    }

    testRun?.let { entry ->
        val message = describe(entry.result)
        LaunchedEffect(entry) { snackbar.showSnackbar(message) }
    }

    picking?.let { target ->
        // Picking "if" leads straight to a second sheet, which must not inherit the first one's scroll position.
        key(target) {
            PluginPickerSheet(
                kind = target.kind,
                onDismiss = { picking = null },
                onPick = { picked(target, it) },
            )
        }
    }

    editing?.let { target ->
        ConfigDialog(
            spec = target.spec,
            initial = target.params,
            variableNames = (variables.keys + draft.variableNames).sorted(),
            triggerValues = draft.triggerValues,
            onDismiss = { editing = null },
            onConfirm = { params ->
                editing = null
                target.onDone(Entry(target.spec.type, params))
            },
        )
    }

    if (confirmingDelete) {
        ConfirmDialog(
            text = stringResource(R.string.delete_confirm),
            confirm = stringResource(R.string.delete),
            onConfirm = { persist { delete(draft.id) } },
            onDismiss = { confirmingDelete = false },
        )
    }

    if (confirmingDiscard) {
        ConfirmDialog(
            text = stringResource(R.string.discard_confirm),
            confirm = stringResource(R.string.discard),
            onConfirm = onClose,
            onDismiss = { confirmingDiscard = false },
        )
    }
}

/** Always in reach below the scrolling editor, also while the keyboard is open. */
@Composable
private fun SaveBar(hint: String?, onSave: () -> Unit) = Column(
    modifier = Modifier
        .background(MaterialTheme.colorScheme.background)
        .navigationBarsPadding()
        .imePadding()
        .padding(horizontal = 16.dp, vertical = 8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
) {
    if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall)
    GoldButton(
        text = stringResource(R.string.save),
        enabled = hint == null,
        onClick = onSave,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun ConfirmDialog(text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

/** Asks for what [macro] needs before it is saved, instead of letting it fail later. */
@Composable
private fun MissingRequirements(macro: Macro, resumeTick: Int) {
    val context = LocalContext.current
    val missing = remember(macro, resumeTick) {
        PluginCatalog.requirementsOf(listOf(macro.copy(enabled = true)), emptySet())
            .filterNot { it.isGranted(context) }
            .sortedBy { it.ordinal }
    }
    if (missing.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(stringResource(R.string.macro_needs), style = MaterialTheme.typography.bodyMedium)
        missing.forEach { key(it) { RequirementCard(it, granted = false) } }
    }
}

@Composable
private fun EntrySection(kind: PluginKind, entries: SnapshotStateList<Entry>, actions: EntryActions) {
    val (title, hint) = when (kind) {
        PluginKind.TRIGGER -> R.string.section_triggers to R.string.section_triggers_hint
        PluginKind.CONSTRAINT -> R.string.section_constraints to R.string.section_constraints_hint
        PluginKind.ACTION -> R.string.section_actions to R.string.section_actions_hint
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SectionHeader(stringResource(title)) {
            TextButton(onClick = { actions.pick(kind) { entries.add(it) } }) { Text(stringResource(R.string.add)) }
        }
        Text(stringResource(hint), style = MaterialTheme.typography.bodySmall)
        EntryList(kind, entries, actions)
    }
}
