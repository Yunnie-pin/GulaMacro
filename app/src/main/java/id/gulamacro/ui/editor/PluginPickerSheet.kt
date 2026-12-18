package id.gulamacro.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.components.PluginIcon

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PluginPickerSheet(kind: PluginKind, onPick: (PluginSpec) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surface) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 24.dp)) {
            Text(
                text = stringResource(kind.pickerTitle()),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            PluginCatalog.ofKind(kind).forEach { spec ->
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

private fun PluginKind.pickerTitle() = when (this) {
    PluginKind.TRIGGER -> R.string.choose_trigger
    PluginKind.CONSTRAINT -> R.string.choose_constraint
    PluginKind.ACTION -> R.string.choose_action
}
