package id.gulamacro.ui.editor

import android.os.Build
import android.widget.Toast
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.MacroText
import id.gulamacro.ui.catalog.PluginCatalog

/** Reads a macro from the clipboard, or says why it cannot. */
@Composable
fun PasteMacro(onPaste: (Macro) -> Unit) {
    val resources = LocalResources.current
    val clipboard = LocalClipboardManager.current
    var error by remember { mutableStateOf<String?>(null) }

    fun paste() {
        val text = clipboard.getText()?.text
        if (text.isNullOrBlank()) {
            error = resources.getString(R.string.paste_empty)
            return
        }
        val macro = try {
            MacroText.read(text)
        } catch (e: IllegalArgumentException) {
            error = resources.getString(R.string.paste_invalid)
            return
        }
        val problem = PluginCatalog.problemIn(macro)
        if (problem == null) onPaste(macro) else error = resources.getString(R.string.paste_unknown, problem)
    }

    Column {
        OutlinedButton(onClick = ::paste, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.paste_macro)) }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
    }
}

@Composable
fun CopyMacro(macro: () -> Macro) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    TextButton(
        modifier = Modifier.fillMaxWidth(),
        onClick = {
            clipboard.setText(AnnotatedString(MacroText.write(macro())))
            // Android 13+ confirms a copy by itself.
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
            }
        },
    ) { Text(stringResource(R.string.copy_macro)) }
}
