package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.editor.problemInText

/** The ways to start a new macro. [onPaste] receives copied text that holds a usable macro. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewMacroSheet(onBlank: () -> Unit, onTemplate: () -> Unit, onPaste: (String) -> Unit, onDismiss: () -> Unit) {
    val resources = LocalResources.current
    val clipboard = LocalClipboardManager.current
    var problem by remember { mutableStateOf<String?>(null) }

    fun paste() {
        val text = clipboard.getText()?.text.orEmpty()
        problem = problemInText(text, resources)
        if (problem == null) onPaste(text)
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(stringResource(R.string.new_macro), style = MaterialTheme.typography.titleLarge)
            SettingCard(stringResource(R.string.new_blank), stringResource(R.string.new_blank_desc), onBlank)
            SettingCard(stringResource(R.string.new_from_template), stringResource(R.string.new_from_template_desc), onTemplate)
            SettingCard(stringResource(R.string.paste_macro), stringResource(R.string.paste_macro_desc), ::paste)
            problem?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
        }
    }
}
