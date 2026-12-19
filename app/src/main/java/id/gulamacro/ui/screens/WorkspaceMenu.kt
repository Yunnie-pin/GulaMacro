package id.gulamacro.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.Workspace
import id.gulamacro.data.Workspaces
import id.gulamacro.ui.components.GulaTextField

/** What the user can do with workspaces. Ids are null for Main. */
internal class WorkspaceActions(
    val open: (String?) -> Unit,
    val create: (String) -> Unit,
    val rename: (Workspace, String) -> Unit,
    val setPaused: (String?, Boolean) -> Unit,
    val delete: (Workspace) -> Unit,
)

private enum class WorkspaceDialog { CREATE, RENAME, DELETE }

/** Title of the macro list. Tapping it switches and manages workspaces; until there are any it shows the app's name. */
@Composable
internal fun WorkspaceTitle(workspaces: Workspaces, actions: WorkspaceActions) {
    val current = workspaces.find(workspaces.open)
    var expanded by remember { mutableStateOf(false) }
    var dialog by remember { mutableStateOf<WorkspaceDialog?>(null) }

    Box {
        Row(
            modifier = Modifier
                .clickable(onClickLabel = stringResource(R.string.workspaces)) { expanded = true }
                .heightIn(min = 48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (workspaces.others.isEmpty()) stringResource(R.string.app_name) else workspaceName(workspaces, current?.id),
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false),
            )
            Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        }
        WorkspaceMenu(workspaces, actions, expanded, onDialog = { dialog = it }, onDismiss = { expanded = false })
    }
    dialog?.let { WorkspaceDialogs(it, workspaces, actions, onDismiss = { dialog = null }) }
}

@Composable
private fun WorkspaceMenu(
    workspaces: Workspaces,
    actions: WorkspaceActions,
    expanded: Boolean,
    onDialog: (WorkspaceDialog) -> Unit,
    onDismiss: () -> Unit,
) {
    val current = workspaces.find(workspaces.open)
    val name = workspaceName(workspaces, current?.id)
    val paused = workspaces.isPaused(current?.id)

    @Composable
    fun Item(text: String, selected: Boolean = false, onClick: () -> Unit) = DropdownMenuItem(
        text = { Text(text) },
        trailingIcon = if (selected) ({ Icon(Icons.Filled.Check, stringResource(R.string.selected_workspace)) }) else null,
        onClick = {
            onDismiss()
            onClick()
        },
    )

    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        (listOf(null) + workspaces.others.map { it.id }).forEach { id ->
            Item(workspaceLabel(workspaces, id), selected = id == current?.id) { actions.open(id) }
        }
        HorizontalDivider()
        Item(stringResource(R.string.new_workspace)) { onDialog(WorkspaceDialog.CREATE) }
        Item(stringResource(if (paused) R.string.resume_workspace else R.string.pause_workspace, name)) {
            actions.setPaused(current?.id, !paused)
        }
        if (current != null) {
            Item(stringResource(R.string.rename_workspace, name)) { onDialog(WorkspaceDialog.RENAME) }
            Item(stringResource(R.string.delete_workspace, name)) { onDialog(WorkspaceDialog.DELETE) }
        }
    }
}

@Composable
private fun WorkspaceDialogs(dialog: WorkspaceDialog, workspaces: Workspaces, actions: WorkspaceActions, onDismiss: () -> Unit) {
    val names = workspaces.others.map { it.name } + stringResource(R.string.main_workspace)
    if (dialog == WorkspaceDialog.CREATE) {
        NameDialog(stringResource(R.string.new_workspace), initial = "", taken = names, onDismiss, actions.create)
        return
    }
    val workspace = workspaces.find(workspaces.open) ?: return
    if (dialog == WorkspaceDialog.RENAME) {
        val title = stringResource(R.string.rename_workspace, workspace.name)
        NameDialog(title, workspace.name, taken = names - workspace.name, onDismiss) { actions.rename(workspace, it) }
        return
    }
    val question = if (workspace.paused) R.string.delete_paused_workspace_confirm else R.string.delete_workspace_confirm
    ConfirmDialog(
        text = stringResource(question, workspace.name),
        confirm = stringResource(R.string.delete),
        onConfirm = {
            onDismiss()
            actions.delete(workspace)
        },
        onDismiss = onDismiss,
    )
}

@Composable
internal fun workspaceName(workspaces: Workspaces, id: String?): String =
    workspaces.find(id)?.name ?: stringResource(R.string.main_workspace)

/** The name, and whether the workspace is paused. */
@Composable
internal fun workspaceLabel(workspaces: Workspaces, id: String?): String {
    val name = workspaceName(workspaces, id)
    return if (workspaces.isPaused(id)) stringResource(R.string.workspace_paused_label, name) else name
}

/** The macro's name, with its workspace once there is more than one. */
@Composable
internal fun macroLabel(macro: Macro, workspaces: Workspaces): String =
    if (workspaces.others.isEmpty()) macro.name else "${macro.name} · ${workspaceName(workspaces, workspaces.idOf(macro))}"

@Composable
private fun NameDialog(title: String, initial: String, taken: List<String>, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var typed by remember { mutableStateOf(initial) }
    val name = typed.trim()
    val isTaken = taken.any { it.equals(name, ignoreCase = true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { GulaTextField(typed, { typed = it }, stringResource(R.string.macro_name), Modifier.fillMaxWidth(), isError = isTaken) },
        confirmButton = {
            TextButton(
                onClick = {
                    onDismiss()
                    onConfirm(name)
                },
                enabled = name.isNotEmpty() && !isTaken,
            ) { Text(stringResource(R.string.save)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
