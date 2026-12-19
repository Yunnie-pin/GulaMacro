package id.gulamacro.ui.screens

import android.app.Activity
import android.os.Build
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.SettingsStore
import id.gulamacro.data.ThemeChoice
import id.gulamacro.data.WorkspaceStore
import id.gulamacro.ui.catalog.AppLanguage
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.SectionHeader
import id.gulamacro.ui.theme.Gold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    store: SettingsStore,
    repository: MacroRepository,
    workspaceStore: WorkspaceStore,
    log: ExecutionLog,
    missingPermissions: Boolean,
    onOpenPermissions: () -> Unit,
    onBack: () -> Unit,
) {
    val settings by store.settings.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }

    SubScreen(
        title = stringResource(R.string.settings),
        onBack = onBack,
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Column(
            modifier = Modifier.padding(padding).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            SectionHeader(stringResource(R.string.section_display))
            ChoiceSetting(R.string.setting_theme, ThemeChoice.entries, settings.theme, { stringResource(it.label) }) { theme ->
                scope.launch {
                    withContext(Dispatchers.IO) { store.setTheme(theme) }
                    // MainActivity reads the theme when it is created.
                    (context as Activity).recreate()
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ChoiceSetting(R.string.setting_language, AppLanguage.entries, AppLanguage.current(context), { stringResource(it.label) }) {
                    it.apply(context)
                }
            }
            SectionHeader(stringResource(R.string.section_automation))
            PauseSetting(settings.paused) { paused -> scope.launch(Dispatchers.IO) { store.setPaused(paused) } }
            SettingCard(
                title = stringResource(R.string.permissions),
                value = stringResource(if (missingPermissions) R.string.permissions_missing else R.string.permissions_complete),
                onClick = onOpenPermissions,
            )
            SectionHeader(stringResource(R.string.section_data))
            TransferSettings(repository, workspaceStore, snackbar)
            ClearLogSetting(log)
            SectionHeader(stringResource(R.string.section_about))
            AboutSettings(snackbar)
        }
    }
}

@Composable
private fun PauseSetting(paused: Boolean, onPausedChange: (Boolean) -> Unit) {
    val title = stringResource(R.string.setting_pause_all)
    AccentCard(accent = if (paused) Gold else MaterialTheme.colorScheme.primary) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = stringResource(if (paused) R.string.pause_all_on else R.string.pause_all_off),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(
            checked = paused,
            onCheckedChange = onPausedChange,
            modifier = Modifier.semantics { contentDescription = title },
        )
    }
}

@Composable
private fun AboutSettings(snackbar: SnackbarHostState) {
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val version = remember { context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty() }
    val noBrowser = stringResource(R.string.no_browser)

    SettingCard(stringResource(R.string.version), version, onClick = null)
    SettingCard(stringResource(R.string.source_code), SOURCE_URL.removePrefix("https://")) {
        try {
            uriHandler.openUri(SOURCE_URL)
        } catch (e: IllegalArgumentException) {
            scope.launch { snackbar.showSnackbar(noBrowser) }
        }
    }
}

private const val SOURCE_URL = "https://github.com/Yunnie-pin/GulaMacro"

private val ThemeChoice.label: Int
    get() = when (this) {
        ThemeChoice.PHONE -> R.string.follow_phone
        ThemeChoice.LIGHT -> R.string.theme_light
        ThemeChoice.DARK -> R.string.theme_dark
    }

/** A setting with a few fixed [options], picked in a dialog. */
@Composable
private fun <T> ChoiceSetting(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onPick: (T) -> Unit,
) {
    var choosing by remember { mutableStateOf(false) }
    SettingCard(stringResource(title), label(selected)) { choosing = true }
    if (choosing) ChoiceDialog(title, options, selected, label, onPick, onDismiss = { choosing = false })
}

@Composable
internal fun <T> ChoiceDialog(
    @StringRes title: Int,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onPick: (T) -> Unit,
    onDismiss: () -> Unit,
) = AlertDialog(
    onDismissRequest = onDismiss,
    title = { Text(stringResource(title)) },
    text = {
        Column(Modifier.verticalScroll(rememberScrollState())) {
            options.forEach { option ->
                OptionRow(label(option), option == selected) {
                    onDismiss()
                    if (option != selected) onPick(option)
                }
            }
        }
    },
    confirmButton = {},
    dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
)

/** Without [onClick] the card only informs. */
@Composable
internal fun SettingCard(title: String, value: String, onClick: (() -> Unit)?) =
    AccentCard(accent = MaterialTheme.colorScheme.primary, onClick = onClick) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(value, style = MaterialTheme.typography.bodySmall)
        }
    }

@Composable
private fun OptionRow(text: String, selected: Boolean, onClick: () -> Unit) = Row(
    modifier = Modifier
        .fillMaxWidth()
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        .heightIn(min = 48.dp),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.CenterVertically,
) {
    RadioButton(selected = selected, onClick = null)
    Text(text, style = MaterialTheme.typography.bodyMedium)
}
