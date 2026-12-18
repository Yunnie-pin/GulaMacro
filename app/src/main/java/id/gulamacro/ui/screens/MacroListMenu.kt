package id.gulamacro.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.MacroTransfer
import id.gulamacro.ui.catalog.MacroTemplates
import id.gulamacro.ui.components.AccentCard
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Overflow menu of the macro list: templates, tiles and shortcuts, variables, export and import. */
@Composable
fun MacroListMenu(
    repository: MacroRepository,
    canExport: Boolean,
    snackbar: SnackbarHostState,
    onOpenTemplate: (Int) -> Unit,
    onOpenQuickRun: () -> Unit,
    onOpenVariables: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var expanded by remember { mutableStateOf(false) }
    var choosingTemplate by remember { mutableStateOf(false) }
    var pendingImport by remember { mutableStateOf<List<Macro>?>(null) }

    fun show(message: String) = scope.launch { snackbar.showSnackbar(message) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val macros = repository.macros.value
        scope.launch {
            val written = withContext(Dispatchers.IO) { writeText(context, uri, MacroTransfer.export(macros)) }
            show(
                if (written) {
                    context.resources.getQuantityString(R.plurals.export_done, macros.size, macros.size)
                } else {
                    context.getString(R.string.export_failed)
                },
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { readText(context, uri) }
            if (text == null) {
                show(context.getString(R.string.import_failed))
                return@launch
            }
            try {
                pendingImport = MacroTransfer.import(text)
            } catch (e: IllegalArgumentException) {
                show(context.getString(R.string.import_invalid))
            }
        }
    }

    IconButton(onClick = { expanded = true }) {
        Icon(Icons.Filled.MoreVert, stringResource(R.string.more_options))
    }
    DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
        DropdownMenuItem(
            text = { Text(stringResource(R.string.new_from_template)) },
            onClick = {
                expanded = false
                choosingTemplate = true
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.quick_run)) },
            onClick = {
                expanded = false
                onOpenQuickRun()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.variables)) },
            onClick = {
                expanded = false
                onOpenVariables()
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.export_macros)) },
            enabled = canExport,
            onClick = {
                expanded = false
                exportLauncher.launch("gulamacro-${LocalDate.now()}.json")
            },
        )
        DropdownMenuItem(
            text = { Text(stringResource(R.string.import_macros)) },
            onClick = {
                expanded = false
                // Some file managers label JSON as plain text or a generic binary.
                importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
            },
        )
    }

    if (choosingTemplate) {
        TemplateDialog(
            onPick = { index ->
                choosingTemplate = false
                onOpenTemplate(index)
            },
            onDismiss = { choosingTemplate = false },
        )
    }

    pendingImport?.let { macros ->
        AlertDialog(
            onDismissRequest = { pendingImport = null },
            text = { Text(pluralStringResource(R.plurals.import_confirm, macros.size, macros.size)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        pendingImport = null
                        scope.launch {
                            withContext(Dispatchers.IO) { repository.addAll(macros) }
                            show(context.resources.getQuantityString(R.plurals.import_done, macros.size, macros.size))
                        }
                    },
                ) { Text(stringResource(R.string.import_action)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingImport = null }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Composable
private fun TemplateDialog(onPick: (Int) -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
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

private fun writeText(context: Context, uri: Uri, text: String): Boolean = try {
    val stream = context.contentResolver.openOutputStream(uri, "wt") ?: throw IOException("No output stream")
    stream.bufferedWriter().use { it.write(text) }
    true
} catch (e: IOException) {
    false
}

private fun readText(context: Context, uri: Uri): String? = try {
    context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
} catch (e: IOException) {
    null
}
