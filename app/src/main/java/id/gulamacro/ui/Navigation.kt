package id.gulamacro.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.snapshots.SnapshotStateList
import androidx.compose.ui.platform.LocalContext
import id.gulamacro.AppGraph
import id.gulamacro.ui.catalog.MacroTemplates
import id.gulamacro.ui.editor.MacroDraft
import id.gulamacro.ui.editor.MacroEditorScreen
import id.gulamacro.ui.screens.LogScreen
import id.gulamacro.ui.screens.MacroListScreen
import id.gulamacro.ui.screens.PermissionsScreen

internal sealed interface Screen {
    data object Macros : Screen
    data class Editor(val macroId: String?) : Screen
    data object Log : Screen
    data object Permissions : Screen
    data class Template(val index: Int) : Screen

    fun encode(): String = when (this) {
        Macros -> MACROS
        Log -> LOG
        Permissions -> PERMISSIONS
        is Editor -> EDITOR + macroId.orEmpty()
        is Template -> TEMPLATE + index
    }

    companion object {
        private const val MACROS = "macros"
        private const val LOG = "log"
        private const val PERMISSIONS = "permissions"
        private const val EDITOR = "editor:"
        private const val TEMPLATE = "template:"

        fun decode(value: String): Screen = when {
            value == LOG -> Log
            value == PERMISSIONS -> Permissions
            value.startsWith(EDITOR) -> Editor(value.removePrefix(EDITOR).ifEmpty { null })
            value.startsWith(TEMPLATE) -> value.removePrefix(TEMPLATE).toIntOrNull()?.let(::Template) ?: Macros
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
    val back = { backStack.removeAt(backStack.lastIndex) }
    val context = LocalContext.current
    BackHandler(enabled = backStack.size > 1) { back() }

    when (val screen = backStack.last()) {
        Screen.Macros -> MacroListScreen(
            repository = graph.macroRepository,
            log = graph.executionLog,
            engine = graph.engine,
            resumeTick = resumeTick,
            onOpenMacro = { backStack += Screen.Editor(it) },
            onOpenTemplate = { backStack += Screen.Template(it) },
            onOpenLog = { backStack += Screen.Log },
            onOpenPermissions = { backStack += Screen.Permissions },
        )
        is Screen.Editor -> MacroEditorScreen(
            repository = graph.macroRepository,
            engine = graph.engine,
            draftKey = screen,
            newDraft = { MacroDraft(graph.macroRepository.macros.value.firstOrNull { it.id == screen.macroId }) },
            onClose = { back() },
        )
        is Screen.Template -> MacroEditorScreen(
            repository = graph.macroRepository,
            engine = graph.engine,
            draftKey = screen,
            newDraft = { MacroDraft.copyOf(MacroTemplates.all[screen.index].toMacro(context::getString)) },
            onClose = { back() },
        )
        Screen.Log -> LogScreen(graph.executionLog, graph.macroRepository, onBack = { back() })
        Screen.Permissions -> PermissionsScreen(graph.macroRepository, resumeTick, onBack = { back() })
    }
}
