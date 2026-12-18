package id.gulamacro.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import id.gulamacro.AppGraph
import id.gulamacro.ui.editor.MacroEditorScreen
import id.gulamacro.ui.screens.LogScreen
import id.gulamacro.ui.screens.MacroListScreen
import id.gulamacro.ui.screens.PermissionsScreen

private sealed interface Screen {
    data object Macros : Screen
    data class Editor(val macroId: String?) : Screen
    data object Log : Screen
    data object Permissions : Screen
}

/** State-based navigation: a small back stack instead of a navigation library. */
@Composable
fun GulaNavigation(graph: AppGraph, resumeTick: Int) {
    val backStack = remember { mutableStateListOf<Screen>(Screen.Macros) }
    val back = { backStack.removeAt(backStack.lastIndex) }
    BackHandler(enabled = backStack.size > 1) { back() }

    when (val screen = backStack.last()) {
        Screen.Macros -> MacroListScreen(
            repository = graph.macroRepository,
            log = graph.executionLog,
            resumeTick = resumeTick,
            onOpenMacro = { backStack += Screen.Editor(it) },
            onOpenLog = { backStack += Screen.Log },
            onOpenPermissions = { backStack += Screen.Permissions },
        )
        is Screen.Editor -> MacroEditorScreen(graph.macroRepository, screen.macroId, onClose = { back() })
        Screen.Log -> LogScreen(graph.executionLog, graph.macroRepository, onBack = { back() })
        Screen.Permissions -> PermissionsScreen(graph.macroRepository, resumeTick, onBack = { back() })
    }
}
