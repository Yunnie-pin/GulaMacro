package id.gulamacro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.gulamacro.ui.catalog.DurationUnit
import id.gulamacro.ui.catalog.Field
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.appLabel

/** "Charging: Connected"; unknown types fall back to their raw name. */
@Composable
fun configSummary(kind: PluginKind, type: String, params: Map<String, String>): String {
    val spec = PluginCatalog.find(kind, type) ?: return type
    val context = LocalContext.current
    val details = spec.fields.mapNotNull { field ->
        val value = params[field.key]?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
        when (field) {
            is Field.Options -> field.choices.firstOrNull { it.value == value }?.let { stringResource(it.label) } ?: value
            is Field.App -> appLabel(context, value)
            is Field.Duration -> value.toLongOrNull()?.let { millis ->
                val unit = DurationUnit.of(millis)
                "${millis / unit.millis} ${stringResource(unit.label)}"
            } ?: value
            // Header values are often passwords.
            is Field.Pairs -> value.lines().joinToString(", ") { it.substringBefore(field.separator).trim() }
            else -> value
        }
    }
    val name = stringResource(spec.name)
    return if (details.isEmpty()) name else "$name: ${details.joinToString(", ")}"
}
