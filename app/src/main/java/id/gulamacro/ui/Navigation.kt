package id.gulamacro.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalContext
import id.gulamacro.AppGraph
import id.gulamacro.data.MacroText
import id.gulamacro.ui.catalog.MacroTemplates
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.deviceOemBrand
import id.gulamacro.ui.catalog.isGranted
import id.gulamacro.ui.editor.MacroDraft
import id.gulamacro.ui.editor.MacroEditorScreen
import id.gulamacro.ui.screens.AiScreen
import id.gulamacro.ui.screens.LogScreen
import id.gulamacro.ui.screens.MacroListScreen
import id.gulamacro.ui.screens.PermissionsScreen
import id.gulamacro.ui.screens.QuickRunScreen
import id.gulamacro.ui.screens.SettingsScreen
import id.gulamacro.ui.screens.VariablesScreen

internal sealed interface Screen {
    data object Macros : Screen
    data class Editor(val macroId: String?) : Screen
    data object Log : Screen
    data object Settings : Screen
    data object Permissions : Screen
    data object Ai : Screen
    data object QuickRun : Screen
    data object Variables : Screen
    data class Template(val index: Int) : Screen
    data class Pasted(val text: String) : Screen

    fun encode(): String = when (this) {
        Macros -> MACROS
        Log -> LOG
        Settings -> SETTINGS
        Permissions -> PERMISSIONS
        Ai -> AI
        QuickRun -> QUICK_RUN
        Variables -> VARIABLES
        is Editor -> EDITOR + macroId.orEmpty()
        is Template -> TEMPLATE + index
        is Pasted -> PASTED + text
    }

    companion object {
        private const val MACROS = "macros"
        private const val LOG = "log"
        private const val SETTINGS = "settings"
        private const val PERMISSIONS = "permissions"
        private const val AI = "ai"
        private const val QUICK_RUN = "quick_run"
        private const val VARIABLES = "variables"
        private const val EDITOR = "editor:"
        private const val TEMPLATE = "template:"
        private const val PASTED = "pasted:"

        fun decode(value: String): Screen = when {
            value == LOG -> Log
            value == SETTINGS -> Settings
            value == PERMISSIONS -> Permissions
            value == AI -> Ai
            value == QUICK_RUN -> QuickRun
            value == VARIABLES -> Variables
            value.startsWith(EDITOR) -> Editor(value.removePrefix(EDITOR).ifEmpty { null })
            value.startsWith(TEMPLATE) -> value.removePrefix(TEMPLATE).toIntOrNull()?.let(::Template) ?: Macros
            value.startsWith(PASTED) -> Pasted(value.removePrefix(PASTED))
            else -> Macros
        }
    }
}

private val BackStackSaver = listSaver<SnapshotStateList<Screen>, String>(
    save = { stack -> stack.map(Screen::encode) },
    restore = { saved -> mutableStateListOf<Screen>().apply { addAll(saved.map(Screen::decode)) } },
)

/** State-based navigation: a small back stack instead of a navigation library. */
@Composable
fun GulaNavigation(graph: AppGraph, resumeTick: Int) {
    val backStack = rememberSaveable(saver = BackStackSaver) { mutableStateListOf<Screen>(Screen.Macros) }
    fun back() {
        backStack.removeAt(backStack.lastIndex)
    }
    // Keeps the search, folded categories and scroll position of the list while another screen is open.
    val listState = rememberSaveableStateHolder()
    val context = LocalContext.current
    BackHandler(enabled = backStack.size > 1) { back() }

    when (val screen = backStack.last()) {
        Screen.Macros -> listState.SaveableStateProvider("macros") {
            MacroListScreen(
                repository = graph.macroRepository,
                log = graph.executionLog,
                missingPermissions = missingPermissions(graph, resumeTick),
                engine = graph.engine,
                settingsStore = graph.settingsStore,
                headerPicture = graph.headerPicture,
                aiConnectionStore = graph.aiConnectionStore,
                assistant = graph.macroAssistant,
                workspaceStore = graph.workspaceStore,
                onOpenMacro = { backStack += Screen.Editor(it) },
                onOpenTemplate = { backStack += Screen.Template(it) },
                onOpenPasted = { backStack += Screen.Pasted(it) },
                onOpenLog = { backStack += Screen.Log },
                onOpenSettings = { backStack += Screen.Settings },
                onOpenPermissions = { backStack += Screen.Permissions },
                onOpenQuickRun = { backStack += Screen.QuickRun },
                onOpenVariables = { backStack += Screen.Variables },
            )
        }
        is Screen.Editor -> MacroEditorScreen(
            repository = graph.macroRepository,
            variableStore = graph.variableStore,
            workspaceStore = graph.workspaceStore,
            engine = graph.engine,
            draftKey = screen,
            log = graph.executionLog,
            aiConnectionStore = graph.aiConnectionStore,
            newAssistant = graph::newAssistant,
            newDraft = {
                val existing = graph.macroRepository.macros.value.firstOrNull { it.id == screen.macroId }
                MacroDraft(existing, newIn = graph.workspaceStore.workspaces.value.open)
            },
            resumeTick = resumeTick,
            onClose = { back() },
        )
        is Screen.Pasted -> MacroEditorScreen(
            repository = graph.macroRepository,
            variableStore = graph.variableStore,
            workspaceStore = graph.workspaceStore,
            engine = graph.engine,
            draftKey = screen,
            log = graph.executionLog,
            aiConnectionStore = graph.aiConnectionStore,
            newAssistant = graph::newAssistant,
            newDraft = {
                MacroDraft(null, newIn = graph.workspaceStore.workspaces.value.open).apply { fill(MacroText.read(screen.text)) }
            },
            resumeTick = resumeTick,
            onClose = { back() },
        )
        is Screen.Template -> MacroEditorScreen(
            repository = graph.macroRepository,
            variableStore = graph.variableStore,
            workspaceStore = graph.workspaceStore,
            engine = graph.engine,
            draftKey = screen,
            log = graph.executionLog,
            aiConnectionStore = graph.aiConnectionStore,
            newAssistant = graph::newAssistant,
            newDraft = {
                val template = MacroTemplates.all[screen.index].toMacro(context::getString)
                MacroDraft.copyOf(template, graph.workspaceStore.workspaces.value.open)
            },
            resumeTick = resumeTick,
            onClose = { back() },
        )
        Screen.Log -> LogScreen(
            log = graph.executionLog,
            repository = graph.macroRepository,
            aiConnectionStore = graph.aiConnectionStore,
            newAssistant = graph::newAssistant,
            resumeTick = resumeTick,
            onOpenMacro = { backStack += Screen.Editor(it) },
            onOpenPermissions = { backStack += Screen.Permissions },
            onBack = { back() },
        )
        Screen.Settings -> SettingsScreen(
            store = graph.settingsStore,
            headerPicture = graph.headerPicture,
            aiConnectionStore = graph.aiConnectionStore,
            repository = graph.macroRepository,
            workspaceStore = graph.workspaceStore,
            log = graph.executionLog,
            missingPermissions = missingPermissions(graph, resumeTick),
            onOpenPermissions = { backStack += Screen.Permissions },
            onOpenAi = { backStack += Screen.Ai },
            onBack = { back() },
        )
        Screen.Ai -> AiScreen(graph.aiConnectionStore, graph.aiClient, onBack = { back() })
        Screen.Permissions -> PermissionsScreen(
            repository = graph.macroRepository,
            quickRunStore = graph.quickRunStore,
            resumeTick = resumeTick,
            onBack = { back() },
        )
        Screen.Variables -> VariablesScreen(graph.variableStore, onBack = { back() })
        Screen.QuickRun -> QuickRunScreen(graph.macroRepository, graph.workspaceStore, graph.quickRunStore, onBack = { back() })
    }
}

/** Whether a macro needs a permission that is not granted, checked again with every [resumeTick]. */
@Composable
private fun missingPermissions(graph: AppGraph, resumeTick: Int): Boolean {
    val macros by graph.macroRepository.macros.collectAsState()
    val quickRun by graph.quickRunStore.quickRun.collectAsState()
    val context = LocalContext.current
    return remember(macros, quickRun, resumeTick) {
        PluginCatalog.requirementsOf(macros, quickRun.macroIds, deviceOemBrand).any { !it.isGranted(context) }
    }
}
