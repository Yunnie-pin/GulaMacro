package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.existingOrNew
import id.gulamacro.core.model.hasTag
import id.gulamacro.ui.components.GulaTextField
import id.gulamacro.ui.components.tagLine
import id.gulamacro.ui.screens.SettingCard

/** The tags of a macro, switched on and off among those in use or typed as new ones. */
@Composable
internal fun TagsSetting(tags: List<String>, inUse: List<String>, onChange: (List<String>) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    SettingCard(stringResource(R.string.tags), tagLine(tags).ifEmpty { stringResource(R.string.none) }) { choosing = true }
    if (!choosing) return

    var typed by remember { mutableStateOf("") }
    // New tags exist only in this draft until the macro is saved, and stay on offer after switching them off.
    var offered by remember { mutableStateOf(inUse + tags.filterNot(inUse::hasTag)) }
    fun addTyped() {
        val tag = offered.existingOrNew(typed) ?: return
        typed = ""
        if (tag !in offered) offered = offered + tag
        if (!tags.hasTag(tag)) onChange(tags + tag)
    }
    AlertDialog(
        onDismissRequest = { choosing = false },
        title = { Text(stringResource(R.string.tags)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    offered.forEach { tag ->
                        val selected = tags.hasTag(tag)
                        FilterChip(
                            selected = selected,
                            onClick = { onChange(if (selected) tags.filterNot { it.equals(tag, ignoreCase = true) } else tags + tag) },
                            label = { Text(tag) },
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    GulaTextField(typed, { typed = it }, stringResource(R.string.new_tag), Modifier.weight(1f))
                    TextButton(onClick = ::addTyped, enabled = typed.isNotBlank()) { Text(stringResource(R.string.add)) }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    addTyped()
                    choosing = false
                },
            ) { Text(stringResource(R.string.done)) }
        },
    )
}
