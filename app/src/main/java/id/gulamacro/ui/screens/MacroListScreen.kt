package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.core.model.Macro
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.QuickRunStore
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.isGranted
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.LogoBadge
import id.gulamacro.ui.components.configSummary
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Gold
import id.gulamacro.ui.theme.Muted
import id.gulamacro.ui.theme.TealDark
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacroListScreen(
    repository: MacroRepository,
    log: ExecutionLog,
    quickRunStore: QuickRunStore,
    engine: MacroEngine,
    resumeTick: Int,
    onOpenMacro: (String?) -> Unit,
    onOpenTemplate: (Int) -> Unit,
    onOpenLog: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenQuickRun: () -> Unit,
    onOpenVariables: () -> Unit,
) {
    val macros by repository.macros.collectAsState()
    val entries by log.entries.collectAsState()
    val quickRun by quickRunStore.quickRun.collectAsState()
    val running by engine.running.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbar = remember { SnackbarHostState() }
    val missingPermissions = remember(macros, quickRun, resumeTick) {
        PluginCatalog.requirementsOf(macros, quickRun.macroIds).any { !it.isGranted(context) }
    }
    val lastFailed = remember(entries) {
        entries.distinctBy { it.result.macroId }.filter { it.result is ExecutionResult.Failed }.map { it.result.macroId }.toSet()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.app_name), color = TealDark) },
                actions = {
                    IconButton(onClick = onOpenLog) {
                        Icon(Icons.AutoMirrored.Filled.List, stringResource(R.string.execution_log))
                    }
                    IconButton(onClick = onOpenPermissions) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.permissions))
                    }
                    MacroListMenu(
                        repository = repository,
                        canExport = macros.isNotEmpty(),
                        snackbar = snackbar,
                        onOpenTemplate = onOpenTemplate,
                        onOpenQuickRun = onOpenQuickRun,
                        onOpenVariables = onOpenVariables,
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            GoldButton(text = stringResource(R.string.new_macro), onClick = { onOpenMacro(null) })
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (missingPermissions) {
                item {
                    AccentCard(accent = Coral, onClick = onOpenPermissions) {
                        Icon(Icons.Filled.Warning, contentDescription = null, tint = Coral)
                        Text(
                            text = stringResource(R.string.permissions_banner),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
            if (macros.isEmpty()) item { EmptyState() }
            items(macros, key = { it.id }) { macro ->
                MacroCard(
                    macro = macro,
                    running = macro.id in running,
                    failed = macro.id in lastFailed,
                    onClick = { onOpenMacro(macro.id) },
                    onToggle = { enabled -> scope.launch(Dispatchers.IO) { repository.save(macro.copy(enabled = enabled)) } },
                )
            }
        }
    }
}

@Composable
private fun MacroCard(
    macro: Macro,
    running: Boolean,
    failed: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val accent = when {
        running -> Gold
        !macro.enabled -> Muted
        failed -> Coral
        else -> MaterialTheme.colorScheme.primary
    }
    AccentCard(accent = accent, onClick = onClick) {
        CardIcon(macro.triggers.firstOrNull()?.let { PluginCatalog.find(PluginKind.TRIGGER, it.type) })
        Column(Modifier.weight(1f)) {
            Text(macro.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = macro.triggers.map { configSummary(PluginKind.TRIGGER, it.type, it.params) }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        Switch(checked = macro.enabled, onCheckedChange = onToggle)
    }
}

@Composable
private fun EmptyState() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoBadge()
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, color = TealDark)
        Text(
            text = stringResource(R.string.empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, start = 24.dp, end = 24.dp),
        )
    }
}
