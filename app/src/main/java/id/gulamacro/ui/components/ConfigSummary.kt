package id.gulamacro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.model.flattened
import id.gulamacro.ui.catalog.DurationUnit
import id.gulamacro.ui.catalog.Field
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import id.gulamacro.ui.catalog.appLabel

/** "Battery level: Below 40%"; unknown types fall back to their raw name. */
@Composable
fun configSummary(kind: PluginKind, type: String, params: Map<String, String>): String {
    val spec = PluginCatalog.find(kind, type) ?: return type
    return withDetails(spec, joinDetails(spec.summary?.let { stringResource(it) }, fieldValues(spec, params)))
}

/** What starts a macro and what it does, by name only: the details can be long, and opening the macro shows them. */
@Composable
fun briefFlow(macro: Macro): String = stringResource(
    R.string.card_flow,
    names(PluginKind.TRIGGER, macro.triggers.map { it.type }),
    names(PluginKind.ACTION, macro.actions.flattened().map { it.type }.filter { it != ActionConfig.IF }),
)

@Composable
private fun names(kind: PluginKind, types: List<String>): String =
    types.distinct().map { configSummary(kind, it, emptyMap()) }.joinToString(", ")

/** A name for a macro the user did not name, from its first trigger and first action. */
@Composable
fun suggestedName(macro: Macro): String {
    val trigger = macro.triggers.firstOrNull()?.let { briefTrigger(it) }.orEmpty()
    val firstAction = macro.actions.flattened().map { it.type }.filter { it != ActionConfig.IF }.take(1)
    return stringResource(R.string.card_flow, trigger, names(PluginKind.ACTION, firstAction))
}

@Composable
private fun briefTrigger(trigger: TriggerConfig): String {
    val spec = PluginCatalog.find(PluginKind.TRIGGER, trigger.type) ?: return trigger.type
    return withDetails(spec, joinDetails(spec.briefSummary?.let { stringResource(it) }, fieldValues(spec, trigger.params)))
}

@Composable
private fun fieldValues(spec: PluginSpec, params: Map<String, String>): List<String?> =
    spec.fields.map { field -> params[field.key]?.takeIf { it.isNotBlank() }?.let { displayValue(field, it) } }

@Composable
private fun withDetails(spec: PluginSpec, details: String): String {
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
    is Field.Text -> field.summary?.let { stringResource(it, value) } ?: value
    is Field.App -> appLabel(LocalContext.current, value)
    is Field.Duration -> value.toLongOrNull()?.let { millis ->
        val unit = DurationUnit.of(millis)
        "${millis / unit.millis} ${stringResource(unit.label)}"
    } ?: value
    // Header values are often passwords.
    is Field.Pairs -> value.lines().joinToString(", ") { it.substringBefore(field.separator).trim() }
    else -> value
}
