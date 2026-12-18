package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.catalog.DurationUnit
import id.gulamacro.ui.catalog.Field
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle

@Composable
fun ConfigDialog(
    spec: PluginSpec,
    initial: Map<String, String>,
    variableNames: List<String>,
    triggerValues: List<String>,
    onConfirm: (Map<String, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val values = remember { mutableStateMapOf<String, String>().apply { putAll(initial) } }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(stringResource(spec.name)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                spec.fields.forEach { field ->
                    FieldInput(field, values[field.key]) { values[field.key] = it }
                    when (field) {
                        is Field.Variable -> SuggestionChips(variableNames) { values[field.key] = it }
                        is Field.FromDevice -> DeviceValuePicker(field.source) { values[field.key] = it }
                        is Field.Text, is Field.Pairs -> {
                            val names = variableNames + triggerValues
                            // Triggers are matched as written, so a "{name}" in them would never be replaced.
                            if (spec.kind != PluginKind.TRIGGER && names.isNotEmpty()) {
                                val prefix = (field as? Field.Text)?.escape?.let { "$it:" }.orEmpty()
                                Text(stringResource(R.string.insert_value), style = MaterialTheme.typography.labelMedium)
                                SuggestionChips(names.map { "{$prefix$it}" }) {
                                    values[field.key] = values[field.key].orEmpty() + it
                                }
                            }
                        }
                        else -> Unit
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = spec.isValid(values),
                onClick = { onConfirm(values.filterValues { it.isNotBlank() }) },
            ) { Text(stringResource(R.string.done)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SuggestionChips(suggestions: List<String>, onPick: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        suggestions.forEach { AssistChip(onClick = { onPick(it) }, label = { Text(it) }) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FieldInput(field: Field, value: String?, onChange: (String) -> Unit) {
    val label = stringResource(field.label)
    when (field) {
        is Field.Options -> Column {
            Text(label, style = MaterialTheme.typography.labelMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                field.choices.forEach { choice ->
                    FilterChip(
                        selected = value == choice.value,
                        onClick = { onChange(choice.value) },
                        label = { Text(stringResource(choice.label)) },
                    )
                }
            }
        }
        is Field.Days -> Column {
            Text(label, style = MaterialTheme.typography.labelMedium)
            val locale = LocalConfiguration.current.locales[0]
            val selected = value?.split(',')?.toSet().orEmpty()
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                DayOfWeek.entries.forEach { day ->
                    val token = day.name.take(3)
                    FilterChip(
                        selected = token in selected,
                        onClick = {
                            val updated = if (token in selected) selected - token else selected + token
                            onChange(DayOfWeek.entries.map { it.name.take(3) }.filter { it in updated }.joinToString(","))
                        },
                        label = { Text(day.getDisplayName(TextStyle.SHORT, locale)) },
                    )
                }
            }
        }
        is Field.App -> AppField(label, value, field.optional, onChange)
        is Field.Time -> TimeField(label, value?.takeIf(field::isValid)?.let(LocalTime::parse), onChange)
        is Field.Duration -> DurationInput(field, label, value, onChange)
        is Field.Text, is Field.Pairs, is Field.Variable, is Field.FromDevice, is Field.Number -> TextInput(
            label = label,
            value = value.orEmpty(),
            isError = !value.isNullOrBlank() && !field.isValid(value),
            // Number keyboards often have no minus key.
            digitsOnly = field is Field.Number && field.range.first >= 0,
            singleLine = !(field is Field.Pairs || field is Field.Text && field.multiline),
            onChange = onChange,
        )
    }
}

/** A number with a choice of unit. Text that is not a number is passed on as typed, so it counts as invalid. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DurationInput(field: Field.Duration, label: String, value: String?, onChange: (String) -> Unit) {
    val initial = remember { value?.toLongOrNull() }
    var unit by remember { mutableStateOf(initial?.let(DurationUnit::of) ?: DurationUnit.SECONDS) }
    var amount by remember { mutableStateOf(initial?.let { (it / unit.millis).toString() }.orEmpty()) }
    fun update() = onChange(amount.toIntOrNull()?.let { (it * unit.millis).toString() } ?: amount)

    Column {
        TextInput(
            label = label,
            value = amount,
            isError = !value.isNullOrBlank() && !field.isValid(value),
            digitsOnly = true,
            onChange = {
                amount = it
                update()
            },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            DurationUnit.entries.forEach { choice ->
                FilterChip(
                    selected = unit == choice,
                    onClick = {
                        unit = choice
                        update()
                    },
                    label = { Text(stringResource(choice.label)) },
                )
            }
        }
    }
}

@Composable
private fun TextInput(
    label: String,
    value: String,
    isError: Boolean,
    digitsOnly: Boolean,
    singleLine: Boolean = true,
    onChange: (String) -> Unit,
) = OutlinedTextField(
    value = value,
    onValueChange = onChange,
    label = { Text(label) },
    singleLine = singleLine,
    isError = isError,
    keyboardOptions = if (digitsOnly) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
    colors = OutlinedTextFieldDefaults.colors(
        focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
    ),
    shape = MaterialTheme.shapes.small,
)
