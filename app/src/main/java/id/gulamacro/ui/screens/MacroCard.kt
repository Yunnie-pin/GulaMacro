package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.gulamacro.core.model.Macro
import id.gulamacro.data.LogEntry
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.ItemsMenu
import id.gulamacro.ui.components.MenuItem
import id.gulamacro.ui.components.briefFlow
import id.gulamacro.ui.components.runStatus
import id.gulamacro.ui.theme.muted

/** A macro in the list. A tap opens it, a long press shows [menu]. */
@Composable
internal fun MacroCard(
    macro: Macro,
    workspace: String?,
    running: Boolean,
    latest: LogEntry?,
    menu: List<MenuItem>,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit,
) = Box {
    var menuOpen by remember { mutableStateOf(false) }
    AccentCard(
        accent = null,
        onClick = onClick,
        onLongClick = { menuOpen = true },
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    ) {
        CardIcon(macro.triggers.firstOrNull()?.let { PluginCatalog.find(PluginKind.TRIGGER, it.type) })
        Column(Modifier.weight(1f)) {
            if (workspace != null) Text(workspace, style = MaterialTheme.typography.labelMedium)
            Text(macro.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(
                text = briefFlow(macro),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            runStatus(running, latest)?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (running) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                )
            }
        }
        Switch(
            checked = macro.enabled,
            onCheckedChange = onToggle,
            modifier = Modifier.padding(start = 12.dp).semantics { contentDescription = macro.name },
        )
    }
    ItemsMenu(menu, menuOpen, onDismiss = { menuOpen = false })
}
