package id.gulamacro.ui.editor

import android.content.res.Resources
import android.os.Build
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.MacroText
import id.gulamacro.ui.catalog.PluginCatalog

/** Why [text] cannot become a macro, or null when it can. */
internal fun problemInText(text: String, resources: Resources, restore: (Macro) -> Macro = { it }): String? {
    if (text.isBlank()) return resources.getString(R.string.paste_empty)
    val macro = try {
        restore(MacroText.read(text))
    } catch (e: IllegalArgumentException) {
        return resources.getString(R.string.paste_invalid)
    }
    return PluginCatalog.problemIn(macro)?.let { resources.getString(R.string.paste_unknown, it) }
}

/** Puts a macro on the clipboard as text. */
@Composable
fun macroCopier(): (Macro) -> Unit {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    return { macro ->
        clipboard.setText(AnnotatedString(MacroText.write(macro)))
        // Android 13+ confirms a copy by itself.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
        }
    }
}
