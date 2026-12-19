package id.gulamacro.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.MacroGroup
import id.gulamacro.core.model.categoryNamed
import id.gulamacro.ui.components.GulaTextField
import id.gulamacro.ui.components.SectionHeader

/** Heading of a group in the macro list. Tapping it folds the group; [onRename] is missing for macros without a category. */
@Composable
internal fun CategoryHeader(group: MacroGroup, folded: Boolean, onFold: () -> Unit, onRename: (() -> Unit)?) {
    val name = group.category ?: stringResource(R.string.no_category)
    SectionHeader(
        title = stringResource(R.string.category_count, name, group.macros.size),
        modifier = Modifier.clickable(
            onClickLabel = stringResource(if (folded) R.string.unfold else R.string.fold),
            onClick = onFold,
        ),
    ) {
        if (onRename != null) {
            IconButton(onClick = onRename) {
                Icon(Icons.Filled.Edit, stringResource(R.string.rename_category, name), tint = MaterialTheme.colorScheme.primary)
            }
        }
        Icon(
            imageVector = if (folded) Icons.Filled.KeyboardArrowDown else Icons.Filled.KeyboardArrowUp,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
internal fun RenameCategoryDialog(category: String, inUse: List<String>, onRename: (String) -> Unit, onDismiss: () -> Unit) {
    var typed by remember { mutableStateOf(category) }
    val others = inUse - category
    val renamed = others.categoryNamed(typed)
    val merges = renamed in others
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.rename_category, category)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                GulaTextField(typed, { typed = it }, stringResource(R.string.category), Modifier.fillMaxWidth())
                if (merges) Text(stringResource(R.string.merge_category_hint, renamed.orEmpty()))
            }
        },
        confirmButton = {
            TextButton(onClick = { renamed?.let(onRename) }, enabled = renamed != null && renamed != category) {
                Text(stringResource(if (merges) R.string.merge else R.string.rename))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
