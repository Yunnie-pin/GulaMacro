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

/** What starts a macro, in few words. Triggers of one type are told together. */
@Composable
fun briefTriggers(triggers: List<TriggerConfig>): String =
    triggers.groupBy { it.type }.values.map { briefTrigger(it) }.joinToString(" · ")

/** What a macro does, by name only: an action's texts can be long, and opening the macro shows them. */
@Composable
fun briefActions(actions: List<ActionConfig>): String = actions.flattened()
    .map { it.type }
    .filter { it != ActionConfig.IF }
    .distinct()
    .map { configSummary(PluginKind.ACTION, it, emptyMap()) }
    .joinToString(", ")

/** A name for a macro the user did not name, from its first trigger and first action. */
@Composable
fun suggestedName(macro: Macro): String {
    val firstAction = macro.actions.flattened().filter { it.type != ActionConfig.IF }.take(1)
    return stringResource(R.string.card_flow, briefTriggers(macro.triggers.take(1)), briefActions(firstAction))
}

@Composable
private fun briefTrigger(alike: List<TriggerConfig>): String {
    val spec = PluginCatalog.find(PluginKind.TRIGGER, alike.first().type) ?: return alike.first().type
    val format = spec.briefSummary?.let { stringResource(it) }
    val details = mergeAlike(alike.map { fieldValues(spec, it.params) }).map { joinDetails(format, it) }
    return withDetails(spec, details.filter { it.isNotEmpty() }.distinct().joinToString(" · "))
}

/** Makes one row of [rows] when they hold every combination of their values, so that no meaning is lost. */
internal fun mergeAlike(rows: List<List<String?>>): List<List<String?>> {
    val columns = rows.first().indices.map { column -> rows.map { it[column] }.distinct() }
    val combinations = columns.fold(1) { product, values -> product * values.size }
    // A missing value means "any", which a list of the other values would hide.
    if (rows.distinct().size != combinations || columns.any { it.size > 1 && null in it }) return rows
    return listOf(columns.map(::oneOf))
}

private fun oneOf(values: List<String?>): String? = when (values.size) {
    1 -> values.single()
    2 -> values.joinToString(" / ")
    else -> "${values.first()} +${values.size - 1}"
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
    is Field.App -> appLabel(LocalContext.current, value)
    is Field.Duration -> value.toLongOrNull()?.let { millis ->
        val unit = DurationUnit.of(millis)
        "${millis / unit.millis} ${stringResource(unit.label)}"
    } ?: value
    // Header values are often passwords.
    is Field.Pairs -> value.lines().joinToString(", ") { it.substringBefore(field.separator).trim() }
    else -> value
}
