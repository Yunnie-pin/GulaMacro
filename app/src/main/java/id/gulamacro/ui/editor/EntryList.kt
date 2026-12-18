package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.configSummary
import id.gulamacro.ui.theme.Gold

/** How the list asks the editor to pick or configure an entry; the result goes to the given callback. */
class EntryActions(
    val pick: (PluginKind, onDone: (Entry) -> Unit) -> Unit,
    val configure: (PluginKind, Entry, onDone: (Entry) -> Unit) -> Unit,
)

/** Entry cards; an "if" entry also shows its branches, which are lists of the same kind. */
@Composable
fun EntryList(kind: PluginKind, entries: SnapshotStateList<Entry>, actions: EntryActions) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        entries.forEachIndexed { index, entry ->
            if (entry.type == ActionConfig.IF) {
                IfBlock(
                    entry = entry,
                    actions = actions,
                    onConditionChange = { entries[index] = entry.copy(condition = it) },
                    onRemove = { entries.removeAt(index) },
                )
            } else {
                EntryCard(
                    spec = PluginCatalog.find(kind, entry.type),
                    text = configSummary(kind, entry.type, entry.params),
                    onClick = { actions.configure(kind, entry) { entries[index] = it } },
                    onRemove = { entries.removeAt(index) },
                )
            }
        }
    }
}

@Composable
private fun IfBlock(
    entry: Entry,
    actions: EntryActions,
    onConditionChange: (Entry) -> Unit,
    onRemove: () -> Unit,
) {
    val condition = entry.condition
    val pickCondition = { actions.pick(PluginKind.CONSTRAINT, onConditionChange) }
    AccentCard(
        accent = Gold,
        onClick = {
            if (condition == null) pickCondition() else actions.configure(PluginKind.CONSTRAINT, condition, onConditionChange)
        },
    ) {
        CardIcon(PluginCatalog.find(PluginKind.ACTION, entry.type))
        Text(
            text = if (condition == null) {
                stringResource(R.string.choose_condition)
            } else {
                stringResource(R.string.if_summary, configSummary(PluginKind.CONSTRAINT, condition.type, condition.params))
            },
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        TextButton(onClick = pickCondition) { Text(stringResource(R.string.change_condition)) }
        RemoveButton(onRemove)
    }
    Branch(stringResource(R.string.if_then), entry.then, actions)
    Branch(stringResource(R.string.if_else), entry.otherwise, actions)
}

@Composable
private fun Branch(title: String, entries: SnapshotStateList<Entry>, actions: EntryActions) {
    Column(Modifier.padding(start = 16.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextButton(onClick = { actions.pick(PluginKind.ACTION) { entries.add(it) } }) {
                Text(stringResource(R.string.add))
            }
        }
        EntryList(PluginKind.ACTION, entries, actions)
    }
}

@Composable
private fun EntryCard(spec: PluginSpec?, text: String, onClick: () -> Unit, onRemove: () -> Unit) {
    AccentCard(accent = MaterialTheme.colorScheme.primary, onClick = onClick) {
        CardIcon(spec)
        Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        RemoveButton(onRemove)
    }
}

@Composable
private fun RemoveButton(onClick: () -> Unit) {
    IconButton(onClick = onClick) {
        Icon(Icons.Filled.Close, stringResource(R.string.remove))
    }
}
