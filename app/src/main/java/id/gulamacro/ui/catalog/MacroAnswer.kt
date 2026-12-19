package id.gulamacro.ui.catalog

import id.gulamacro.core.model.Macro
import id.gulamacro.data.MacroText

/** Why an AI [answer] is not a usable macro, in words the model can act on, or null when it is one. */
internal fun problemInAnswer(answer: String, restore: (Macro) -> Macro = { it }): String? = try {
    PluginCatalog.problemIn(restore(MacroText.read(answer)))?.let { "\"$it\" is unknown or has params that are not valid" }
} catch (e: IllegalArgumentException) {
    "it is not one complete JSON object with a name, triggers and actions"
}
