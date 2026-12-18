package id.gulamacro.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.components.PluginIcon

/** Below this many choices a search field only takes space. */
private const val SEARCH_FROM = 8

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginPickerSheet(kind: PluginKind, onPick: (PluginSpec) -> Unit, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val specs = PluginCatalog.ofKind(kind)
    var query by remember { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                text = stringResource(kind.pickerTitle()),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            if (specs.size >= SEARCH_FROM) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.search)) },
                    singleLine = true,
                    shape = MaterialTheme.shapes.small,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
            val found = specs.filter { spec ->
                listOf(spec.name, spec.description).any { resources.getString(it).contains(query.trim(), ignoreCase = true) }
            }
            if (found.isEmpty()) {
                Text(
                    text = stringResource(R.string.search_nothing),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(16.dp),
                )
            }
            found.groupBy { it.group }.forEach { (group, members) ->
                Text(
                    text = stringResource(group.title),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
                )
                members.forEach { spec ->
                    ListItem(
                        headlineContent = { Text(stringResource(spec.name), style = MaterialTheme.typography.titleMedium) },
                        leadingContent = { PluginIcon(spec) },
                        supportingContent = { Text(stringResource(spec.description)) },
                        modifier = Modifier.clickable { onPick(spec) },
                    )
                }
            }
        }
    }
}

private fun PluginKind.pickerTitle() = when (this) {
    PluginKind.TRIGGER -> R.string.choose_trigger
    PluginKind.CONSTRAINT -> R.string.choose_constraint
    PluginKind.ACTION -> R.string.choose_action
}
