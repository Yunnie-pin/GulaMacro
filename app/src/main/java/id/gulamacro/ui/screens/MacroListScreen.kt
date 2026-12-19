package id.gulamacro.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.byCategory
import id.gulamacro.core.model.categories
import id.gulamacro.core.model.flattened
import id.gulamacro.core.model.matching
import id.gulamacro.core.model.tagNames
import id.gulamacro.core.model.tags
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.LogEntry
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.SettingsStore
import id.gulamacro.data.WorkspaceStore
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.LogoBadge
import id.gulamacro.ui.components.configSummary
import id.gulamacro.ui.components.runStatus
import id.gulamacro.ui.components.tagLine
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Gold
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MacroListScreen(
    repository: MacroRepository,
    log: ExecutionLog,
    missingPermissions: Boolean,
    engine: MacroEngine,
    settingsStore: SettingsStore,
    workspaceStore: WorkspaceStore,
    onOpenMacro: (String?) -> Unit,
    onOpenTemplate: (Int) -> Unit,
    onOpenLog: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenQuickRun: () -> Unit,
    onOpenVariables: () -> Unit,
) {
    val macros by repository.macros.collectAsState()
    val entries by log.entries.collectAsState()
    val settings by settingsStore.settings.collectAsState()
    val workspaces by workspaceStore.workspaces.collectAsState()
    val running by engine.running.collectAsState()
    val scope = rememberCoroutineScope()
    var choosingTemplate by remember { mutableStateOf(false) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var foldedCategories by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var chosenTags by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val tags = remember(macros) { macros.tags() }
    val matches = remember(macros, query, chosenTags) { macros.matching(query, chosenTags.filter { it in tags }) }
    val here = matches.filter { workspaces.idOf(it) == workspaces.find(workspaces.open)?.id }
    // Otherwise a macro in another workspace would look deleted.
    val elsewhere = searching && here.isEmpty() && matches.isNotEmpty()
    val shown = if (elsewhere) matches else here
    val groups = remember(shown) { shown.byCategory() }
    val latestRuns = remember(entries) { entries.distinctBy { it.result.macroId }.associateBy { it.result.macroId } }

    fun closeSearch() {
        searching = false
        query = ""
        chosenTags = emptyList()
    }
    BackHandler(enabled = searching) { closeSearch() }

    fun persist(block: WorkspaceStore.() -> Unit) {
        scope.launch(Dispatchers.IO) { workspaceStore.block() }
    }
    val workspaceActions = WorkspaceActions(
        open = { persist { open(it) } },
        create = { persist { create(it) } },
        rename = { workspace, name -> persist { rename(workspace.id, name) } },
        setPaused = { id, paused -> persist { setPaused(id, paused) } },
        delete = { workspace ->
            persist {
                repository.moveToMain(workspace.id, turnOff = workspace.paused)
                delete(workspace.id)
            }
        },
    )

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { WorkspaceTitle(workspaces, workspaceActions) },
                actions = {
                    IconButton(onClick = { if (searching) closeSearch() else searching = true }) {
                        if (searching) {
                            Icon(Icons.Filled.Close, stringResource(R.string.close_search))
                        } else {
                            Icon(Icons.Filled.Search, stringResource(R.string.search))
                        }
                    }
                    IconButton(onClick = onOpenLog) {
                        Icon(Icons.AutoMirrored.Filled.List, stringResource(R.string.execution_log))
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Filled.Settings, stringResource(R.string.settings))
                    }
                    MacroListMenu(
                        onChooseTemplate = { choosingTemplate = true },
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
        Column(Modifier.padding(padding)) {
            if (searching) MacroSearch(query, { query = it }, tags, chosenTags) { chosenTags = it }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (settings.paused) {
                    item {
                        PausedBanner(stringResource(R.string.paused_banner)) {
                            scope.launch(Dispatchers.IO) { settingsStore.setPaused(false) }
                        }
                    }
                } else if (workspaces.isPaused(workspaces.open)) {
                    item {
                        PausedBanner(stringResource(R.string.workspace_paused_banner, workspaceName(workspaces, workspaces.open))) {
                            workspaceActions.setPaused(workspaces.open, false)
                        }
                    }
                }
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
                if (searching && shown.isEmpty()) {
                    item { Text(stringResource(R.string.search_nothing), style = MaterialTheme.typography.bodyMedium) }
                }
                if (elsewhere) {
                    item { Text(stringResource(R.string.search_elsewhere), style = MaterialTheme.typography.bodyMedium) }
                }
                if (!searching && shown.isEmpty()) item { EmptyState(onChooseTemplate = { choosingTemplate = true }) }
                val hasCategories = groups.any { it.category != null }
                groups.forEach { group ->
                    val key = group.category.orEmpty()
                    // A search shows its matches, also in folded categories.
                    val folded = hasCategories && !searching && key in foldedCategories
                    if (hasCategories) {
                        item(key = "category:$key") {
                            CategoryHeader(
                                group = group,
                                folded = folded,
                                onFold = {
                                    foldedCategories = if (key in foldedCategories) foldedCategories - key else foldedCategories + key
                                },
                                onRename = group.category?.let { { renaming = it } },
                            )
                        }
                    }
                    if (folded) return@forEach
                    items(group.macros, key = { it.id }) { macro ->
                        MacroCard(
                            macro = macro,
                            workspace = if (elsewhere) workspaceName(workspaces, workspaces.idOf(macro)) else null,
                            running = macro.id in running,
                            latest = latestRuns[macro.id],
                            onClick = { onOpenMacro(macro.id) },
                            onToggle = { enabled -> scope.launch(Dispatchers.IO) { repository.save(macro.copy(enabled = enabled)) } },
                        )
                    }
                }
            }
        }
    }

    renaming?.let { category ->
        RenameCategoryDialog(
            category = category,
            inUse = macros.categories(),
            onRename = { name ->
                renaming = null
                scope.launch(Dispatchers.IO) { repository.renameCategory(category, name) }
            },
            onDismiss = { renaming = null },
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
}

@Composable
private fun PausedBanner(text: String, onResume: () -> Unit) = AccentCard(accent = Gold) {
    Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
    TextButton(onClick = onResume) { Text(stringResource(R.string.resume)) }
}

@Composable
private fun MacroCard(
    macro: Macro,
    workspace: String?,
    running: Boolean,
    latest: LogEntry?,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) {
    val accent = when {
        running -> Gold
        !macro.enabled -> MaterialTheme.colorScheme.outlineVariant
        latest?.result is ExecutionResult.Failed -> Coral
        else -> MaterialTheme.colorScheme.primary
    }
    AccentCard(accent = accent, onClick = onClick) {
        CardIcon(macro.triggers.firstOrNull()?.let { PluginCatalog.find(PluginKind.TRIGGER, it.type) })
        Column(Modifier.weight(1f)) {
            if (workspace != null) Text(workspace, style = MaterialTheme.typography.labelMedium)
            Text(macro.name, style = MaterialTheme.typography.titleMedium)
            Text(
                text = macro.triggers.map { configSummary(PluginKind.TRIGGER, it.type, it.params) }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = stringResource(R.string.card_actions, actionNames(macro)),
                style = MaterialTheme.typography.bodySmall,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            tagLine(macro.tagNames).takeIf { it.isNotEmpty() }?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            runStatus(running, latest)?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
        Switch(
            checked = macro.enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.semantics { contentDescription = macro.name },
        )
    }
}

/** Names only: an action's texts can be long, and tapping the card shows them. */
@Composable
private fun actionNames(macro: Macro): String = macro.actions.flattened()
    .map { it.type }
    .filter { it != ActionConfig.IF }
    .distinct()
    .map { configSummary(PluginKind.ACTION, it, emptyMap()) }
    .joinToString(", ")

@Composable
private fun EmptyState(onChooseTemplate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 64.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        LogoBadge()
        Spacer(Modifier.height(24.dp))
        Text(stringResource(R.string.empty_title), style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
        Text(
            text = stringResource(R.string.empty_hint),
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 8.dp, start = 24.dp, end = 24.dp),
        )
        OutlinedButton(onClick = onChooseTemplate, modifier = Modifier.padding(top = 16.dp)) {
            Text(stringResource(R.string.new_from_template))
        }
    }
}
