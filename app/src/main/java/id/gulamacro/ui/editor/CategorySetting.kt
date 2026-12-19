package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.core.model.categoryNamed
import id.gulamacro.ui.components.GulaTextField
import id.gulamacro.ui.screens.OptionRow
import id.gulamacro.ui.screens.SettingCard

/** The category of a macro, picked from those in use or typed as a new one. */
@Composable
internal fun CategorySetting(category: String?, inUse: List<String>, onPick: (String?) -> Unit) {
    var choosing by remember { mutableStateOf(false) }
    SettingCard(stringResource(R.string.category), category ?: stringResource(R.string.none)) { choosing = true }
    if (!choosing) return

    var typed by remember { mutableStateOf("") }
    fun pick(choice: String?) {
        choosing = false
        onPick(choice)
    }
    AlertDialog(
        onDismissRequest = { choosing = false },
        title = { Text(stringResource(R.string.category)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                OptionRow(stringResource(R.string.none), category == null) { pick(null) }
                // A new category exists only in this draft until the macro is saved.
                (inUse + listOfNotNull(category)).distinct().forEach { option ->
                    OptionRow(option, option == category) { pick(option) }
                }
                GulaTextField(typed, { typed = it }, stringResource(R.string.new_category), Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            TextButton(onClick = { pick(inUse.categoryNamed(typed)) }, enabled = typed.isNotBlank()) {
                Text(stringResource(R.string.use_category))
            }
        },
        dismissButton = { TextButton(onClick = { choosing = false }) { Text(stringResource(R.string.cancel)) } },
    )
}
