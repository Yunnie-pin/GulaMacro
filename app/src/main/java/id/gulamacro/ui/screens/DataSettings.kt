package id.gulamacro.ui.screens

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.MacroTransfer
import id.gulamacro.data.WorkspaceStore
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
internal fun TransferSettings(repository: MacroRepository, workspaceStore: WorkspaceStore, snackbar: SnackbarHostState) {
    val macros by repository.macros.collectAsState()
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    var pendingImport by remember { mutableStateOf<List<Macro>?>(null) }

    fun show(message: String) = scope.launch { snackbar.showSnackbar(message) }

    val exportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val exported = repository.macros.value
        scope.launch {
            val written = withContext(Dispatchers.IO) { writeText(context, uri, MacroTransfer.export(exported)) }
            show(
                if (written) {
                    resources.getQuantityString(R.plurals.export_done, exported.size, exported.size)
                } else {
                    resources.getString(R.string.export_failed)
                },
            )
        }
    }
    val importLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) { readText(context, uri) }
            if (text == null) {
                show(resources.getString(R.string.import_failed))
                return@launch
            }
            try {
                pendingImport = MacroTransfer.import(text, workspaceStore.workspaces.value.open)
            } catch (e: IllegalArgumentException) {
                show(resources.getString(R.string.import_invalid))
            }
        }
    }

    SettingCard(
        title = stringResource(R.string.export_macros),
        value = stringResource(if (macros.isEmpty()) R.string.export_empty else R.string.export_hint),
        onClick = if (macros.isEmpty()) null else ({ exportLauncher.launch("gulamacro-${LocalDate.now()}.json") }),
    )
    SettingCard(stringResource(R.string.import_macros), stringResource(R.string.import_hint)) {
        // Some file managers label JSON as plain text or a generic binary.
        importLauncher.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
    }

    pendingImport?.let { imported ->
        ConfirmDialog(
            text = pluralStringResource(R.plurals.import_confirm, imported.size, imported.size),
            confirm = stringResource(R.string.import_action),
            onConfirm = {
                pendingImport = null
                scope.launch {
                    withContext(Dispatchers.IO) { repository.addAll(imported) }
                    show(resources.getQuantityString(R.plurals.import_done, imported.size, imported.size))
                }
            },
            onDismiss = { pendingImport = null },
        )
    }
}

@Composable
internal fun ClearLogSetting(log: ExecutionLog) {
    val entries by log.entries.collectAsState()
    val scope = rememberCoroutineScope()
    var confirming by remember { mutableStateOf(false) }

    SettingCard(
        title = stringResource(R.string.clear_log),
        value = if (entries.isEmpty()) {
            stringResource(R.string.log_empty)
        } else {
            pluralStringResource(R.plurals.log_entries, entries.size, entries.size)
        },
        onClick = if (entries.isEmpty()) null else ({ confirming = true }),
    )
    if (!confirming) return
    ConfirmDialog(
        text = stringResource(R.string.clear_log_confirm),
        confirm = stringResource(R.string.clear_log_action),
        onConfirm = {
            confirming = false
            scope.launch(Dispatchers.IO) { log.clear() }
        },
        onDismiss = { confirming = false },
    )
}

@Composable
internal fun ConfirmDialog(text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) = AlertDialog(
    onDismissRequest = onDismiss,
    text = { Text(text) },
    confirmButton = { TextButton(onClick = onConfirm) { Text(confirm) } },
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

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
