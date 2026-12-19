package id.gulamacro.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.QuickRun
import id.gulamacro.data.QuickRunStore
import id.gulamacro.data.WorkspaceStore
import id.gulamacro.data.Workspaces
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.SectionHeader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Chooses which macros the Quick Settings tiles and launcher shortcuts run. */
@Composable
fun QuickRunScreen(repository: MacroRepository, workspaceStore: WorkspaceStore, store: QuickRunStore, onBack: () -> Unit) {
    val macros by repository.macros.collectAsState()
    val workspaces by workspaceStore.workspaces.collectAsState()
    val quickRun by store.quickRun.collectAsState()
    val scope = rememberCoroutineScope()
    var choosingSlot by remember { mutableStateOf<Int?>(null) }
    val shortcuts = quickRun.shortcutMacros(macros).map { it.id }

    fun persist(change: QuickRunStore.() -> Unit) {
        scope.launch(Dispatchers.IO) { store.change() }
    }

    SubScreen(title = stringResource(R.string.quick_run), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item { Text(stringResource(R.string.quick_run_hint), style = MaterialTheme.typography.bodyMedium) }
            item { SectionHeader(stringResource(R.string.section_tiles)) }
            item { Text(stringResource(R.string.section_tiles_hint), style = MaterialTheme.typography.bodySmall) }
            items(QuickRun.TILE_SLOTS) { slot ->
                val macro = quickRun.tileMacro(slot, macros)
                AccentCard(
                    accent = if (macro == null) MaterialTheme.colorScheme.outlineVariant else MaterialTheme.colorScheme.primary,
                    onClick = { choosingSlot = slot },
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.tile_number, slot + 1), style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = macro?.let { macroLabel(it, workspaces) } ?: stringResource(R.string.tile_unassigned),
                            style = MaterialTheme.typography.titleMedium,
                        )
                    }
                }
            }
            item { SectionHeader(stringResource(R.string.section_shortcuts)) }
            item {
                Text(
                    text = stringResource(R.string.section_shortcuts_hint, QuickRun.MAX_SHORTCUTS),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            items(macros, key = { it.id }) { macro ->
                val selected = macro.id in shortcuts
                AccentCard(accent = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant) {
                    Text(macroLabel(macro, workspaces), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Switch(
                        checked = selected,
                        enabled = selected || shortcuts.size < QuickRun.MAX_SHORTCUTS,
                        onCheckedChange = { persist { setShortcut(macro.id, it, macros) } },
                        modifier = Modifier.semantics { contentDescription = macro.name },
                    )
                }
            }
        }
    }

    choosingSlot?.let { slot ->
        MacroChoiceDialog(
            macros = macros,
            workspaces = workspaces,
            onPick = { macroId ->
                persist { setTile(slot, macroId) }
                choosingSlot = null
            },
            onDismiss = { choosingSlot = null },
        )
    }
}

@Composable
private fun MacroChoiceDialog(macros: List<Macro>, workspaces: Workspaces, onPick: (String?) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.choose_macro)) },
        text = {
            LazyColumn {
                item { ChoiceRow(stringResource(R.string.none)) { onPick(null) } }
                items(macros, key = { it.id }) { macro -> ChoiceRow(macroLabel(macro, workspaces)) { onPick(macro.id) } }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@Composable
private fun ChoiceRow(text: String, onClick: () -> Unit) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .heightIn(min = 48.dp)
            .wrapContentHeight(),
    )
}
