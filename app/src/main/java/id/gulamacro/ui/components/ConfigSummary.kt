package id.gulamacro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.gulamacro.ui.catalog.DurationUnit
import id.gulamacro.ui.catalog.Field
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.appLabel

/** "Battery level: Below 40%"; unknown types fall back to their raw name. */
@Composable
fun configSummary(kind: PluginKind, type: String, params: Map<String, String>): String {
    val spec = PluginCatalog.find(kind, type) ?: return type
    val values = spec.fields.map { field -> params[field.key]?.takeIf { it.isNotBlank() }?.let { displayValue(field, it) } }
    val details = joinDetails(spec.summary?.let { stringResource(it) }, values)
    val name = stringResource(spec.name)
    return if (details.isEmpty()) name else "$name: $details"
}

/** Fills [format] with the [values] in field order, or lists them when there is no format. Missing values are null. */
internal fun joinDetails(format: String?, values: List<String?>): String = when {
    values.all { it == null } -> ""
    format == null -> values.filterNotNull().joinToString(", ")
    else -> format.format(*values.map { it.orEmpty() }.toTypedArray())
}

@Composable
private fun displayValue(field: Field, value: String): String = when (field) {
    is Field.Options -> field.choices.firstOrNull { it.value == value }?.let { stringResource(it.label) } ?: value
    is Field.App -> appLabel(LocalContext.current, value)
    is Field.Duration -> value.toLongOrNull()?.let { millis ->
        val unit = DurationUnit.of(millis)
        "${millis / unit.millis} ${stringResource(unit.label)}"
    } ?: value
    // Header values are often passwords.
    is Field.Pairs -> value.lines().joinToString(", ") { it.substringBefore(field.separator).trim() }
    else -> value
}
