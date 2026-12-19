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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.MacroEngine
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.byCategory
import id.gulamacro.core.model.categories
import id.gulamacro.core.model.duplicate
import id.gulamacro.core.model.matching
import id.gulamacro.core.model.tags
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.AiConnectionStore
import id.gulamacro.data.AssistantState
import id.gulamacro.data.HeaderChoice
import id.gulamacro.data.HeaderPicture
import id.gulamacro.data.MacroAssistant
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.SettingsStore
import id.gulamacro.data.WorkspaceStore
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.LogoBadge
import id.gulamacro.ui.components.MenuItem
import id.gulamacro.ui.components.OverflowMenu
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
    headerPicture: HeaderPicture,
    aiConnectionStore: AiConnectionStore,
    assistant: MacroAssistant,
    workspaceStore: WorkspaceStore,
    onOpenMacro: (String?) -> Unit,
    onOpenTemplate: (Int) -> Unit,
    onOpenPasted: (String) -> Unit,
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
    var startingMacro by remember { mutableStateOf(false) }
    var choosingTemplate by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf<Macro?>(null) }
    var deleting by remember { mutableStateOf<Macro?>(null) }
    var renaming by remember { mutableStateOf<String?>(null) }
    val hasAi by aiConnectionStore.hasConnection.collectAsState()
    val assistantState by assistant.state.collectAsState()
    var request by rememberSaveable { mutableStateOf("") }
    var describing by rememberSaveable { mutableStateOf(false) }

    fun openAnswer(answer: String) {
        request = ""
        describing = false
        onOpenPasted(answer)
    }

    // Here and not in the header, which does not exist while it is scrolled off the screen.
    LaunchedEffect(assistantState) {
        (assistantState as? AssistantState.Done)?.let {
            assistant.reset()
            openAnswer(it.answer)
        }
    }

    var foldedCategories by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    var chosenTags by rememberSaveable { mutableStateOf(emptyList<String>()) }
    val tags = remember(macros) { macros.tags() }
    val matches = remember(macros, query, chosenTags) { macros.matching(query, chosenTags.filter { it in tags }) }
    val (shown, elsewhere) = remember(matches, workspaces, searching) { workspaces.listed(matches, searching) }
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

    fun change(block: MacroRepository.() -> Unit) {
        scope.launch(Dispatchers.IO) { repository.block() }
    }

    fun menuOf(macro: Macro, copyName: String) = buildList {
        add(MenuItem(R.string.run_now, enabled = macro.id !in running) { engine.runNow(macro) })
        add(MenuItem(R.string.duplicate) { change { save(macro.duplicate(copyName)) } })
        if (workspaces.others.isNotEmpty()) add(MenuItem(R.string.move_to_workspace) { moving = macro })
        add(MenuItem(R.string.delete) { deleting = macro })
    }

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
                    OverflowMenu(
                        listOf(
                            MenuItem(R.string.execution_log, onClick = onOpenLog),
                            MenuItem(R.string.quick_run, onClick = onOpenQuickRun),
                            MenuItem(R.string.variables, onClick = onOpenVariables),
                            MenuItem(R.string.settings, onClick = onOpenSettings),
                        ),
                    )
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { startingMacro = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary,
            ) {
                Icon(Icons.Filled.Add, stringResource(R.string.new_macro))
            }
        },
    ) { padding ->
        Column(Modifier.padding(padding)) {
            if (searching) MacroSearch(query, { query = it }, tags, chosenTags) { chosenTags = it }
            LazyColumn(
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (!searching && settings.header != HeaderChoice.HIDDEN) {
                    item(key = "assistant") {
                        AssistantHeader(
                            open = describing,
                            onOpenChange = { describing = it },
                            choice = settings.header,
                            picture = headerPicture,
                            request = request,
                            onRequestChange = { request = it },
                            state = assistantState,
                            onAsk = if (hasAi) assistant::ask else null,
                            onReset = assistant::reset,
                            onAnswer = ::openAnswer,
                        )
                    }
                }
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
                            menu = menuOf(macro, stringResource(R.string.copy_name, macro.name)),
                            onClick = { onOpenMacro(macro.id) },
                            onToggle = { enabled -> change { save(macro.copy(enabled = enabled)) } },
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
                change { renameCategory(category, name) }
            },
            onDismiss = { renaming = null },
        )
    }

    moving?.let { macro ->
        ChoiceDialog(
            title = R.string.move_to_workspace,
            options = listOf(null) + workspaces.others.map { it.id },
            selected = workspaces.idOf(macro),
            label = { workspaceLabel(workspaces, it) },
            onPick = { change { save(macro.copy(workspace = it)) } },
            onDismiss = { moving = null },
        )
    }

    deleting?.let { macro ->
        ConfirmDialog(
            text = stringResource(R.string.delete_named_confirm, macro.name),
            confirm = stringResource(R.string.delete),
            onConfirm = {
                deleting = null
                change { delete(macro.id) }
            },
            onDismiss = { deleting = null },
        )
    }

    if (startingMacro) {
        fun start(open: () -> Unit) {
            startingMacro = false
            open()
        }
        NewMacroSheet(
            onBlank = { start { onOpenMacro(null) } },
            onTemplate = { start { choosingTemplate = true } },
            onPaste = { text -> start { onOpenPasted(text) } },
            onDismiss = { startingMacro = false },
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
