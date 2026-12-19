package id.gulamacro.ui.editor

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import id.gulamacro.core.model.categories
import id.gulamacro.core.model.existingOrNew
import id.gulamacro.core.model.hasTag
import id.gulamacro.core.model.tags
import id.gulamacro.data.Workspaces
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.GulaTextField
import id.gulamacro.ui.components.tagLine
import id.gulamacro.ui.screens.workspaceLabel
import id.gulamacro.ui.theme.muted

/** One line for where the macro is found again: its category, tags and workspace. Tapping it opens a sheet to change them. */
@Composable
internal fun OrganizeSetting(draft: MacroDraft, macros: List<Macro>, workspaces: Workspaces) {
    var open by remember { mutableStateOf(false) }
    val workspace = if (workspaces.others.isEmpty()) null else workspaceLabel(workspaces, draft.workspace)
    val chosen = listOfNotNull(draft.category, tagLine(draft.tags).ifEmpty { null }, workspace)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.organize)) { open = true }
            .heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (chosen.isEmpty()) stringResource(R.string.organize_hint) else chosen.joinToString(" · "),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.muted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = MaterialTheme.colorScheme.muted)
    }
    if (open) OrganizeSheet(draft, macros, workspaces, onDismiss = { open = false })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun OrganizeSheet(draft: MacroDraft, macros: List<Macro>, workspaces: Workspaces, onDismiss: () -> Unit) {
    // New names exist only in this draft until the macro is saved, and stay on offer after switching them off.
    var categories by remember { mutableStateOf((macros.categories() + listOfNotNull(draft.category)).distinct()) }
    var tags by remember { mutableStateOf(macros.tags().let { inUse -> inUse + draft.tags.filterNot(inUse::hasTag) }) }
    var newCategory by remember { mutableStateOf("") }
    var newTag by remember { mutableStateOf("") }

    fun addCategory() {
        val category = categories.existingOrNew(newCategory) ?: return
        newCategory = ""
        if (category !in categories) categories = categories + category
        draft.category = category
    }

    fun addTag() {
        val tag = tags.existingOrNew(newTag) ?: return
        newTag = ""
        if (tag !in tags) tags = tags + tag
        if (!draft.tags.hasTag(tag)) draft.tags += tag
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(stringResource(R.string.category), style = MaterialTheme.typography.titleMedium)
                Chips(categories, { it }, { it == draft.category }) { draft.category = if (it == draft.category) null else it }
                AddField(newCategory, { newCategory = it }, stringResource(R.string.new_category), ::addCategory)

                Text(stringResource(R.string.tags), style = MaterialTheme.typography.titleMedium)
                Chips(tags, { it }, draft.tags::hasTag) { tag ->
                    draft.tags = if (draft.tags.hasTag(tag)) draft.tags.filterNot { it.equals(tag, ignoreCase = true) } else draft.tags + tag
                }
                AddField(newTag, { newTag = it }, stringResource(R.string.new_tag), ::addTag)

                if (workspaces.others.isNotEmpty()) {
                    Text(stringResource(R.string.workspace), style = MaterialTheme.typography.titleMedium)
                    Chips(
                        options = listOf(null) + workspaces.others.map { it.id },
                        label = { workspaceLabel(workspaces, it) },
                        isSelected = { it == workspaces.find(draft.workspace)?.id },
                        onClick = { draft.workspace = it },
                    )
                }
            }
            GoldButton(
                text = stringResource(R.string.done),
                onClick = {
                    addCategory()
                    addTag()
                    onDismiss()
                },
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun <T> Chips(options: List<T>, label: @Composable (T) -> String, isSelected: (T) -> Boolean, onClick: (T) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        options.forEach { option ->
            FilterChip(selected = isSelected(option), onClick = { onClick(option) }, label = { Text(label(option)) })
        }
    }

@Composable
private fun AddField(typed: String, onType: (String) -> Unit, label: String, onAdd: () -> Unit) =
    Row(verticalAlignment = Alignment.CenterVertically) {
        GulaTextField(typed, onType, label, Modifier.weight(1f))
        TextButton(onClick = onAdd, enabled = typed.isNotBlank()) { Text(stringResource(R.string.add)) }
    }
