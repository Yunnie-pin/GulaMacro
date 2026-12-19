package id.gulamacro.ui.screens

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.catalog.MacroTemplates
import id.gulamacro.ui.components.AccentCard

/** Overflow menu of the macro list: everything that is not a macro. */
@Composable
fun MacroListMenu(
    onOpenLog: () -> Unit,
    onChooseTemplate: () -> Unit,
    onOpenQuickRun: () -> Unit,
    onOpenVariables: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Item(@StringRes text: Int, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(stringResource(text)) },
        onClick = {
            expanded = false
            onClick()
        },
    )

    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        Item(R.string.new_from_template, onChooseTemplate)
        Item(R.string.execution_log, onOpenLog)
        Item(R.string.quick_run, onOpenQuickRun)
        Item(R.string.variables, onOpenVariables)
        Item(R.string.settings, onOpenSettings)
    }
}

@Composable
fun TemplateDialog(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.new_from_template)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MacroTemplates.all.forEachIndexed { index, template ->
                    AccentCard(accent = MaterialTheme.colorScheme.primary, onClick = { onPick(index) }) {
                        Column {
                            Text(stringResource(template.name), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(template.description), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}
