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
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.ui.catalog.Field
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.catalog.PluginSpec
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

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
                        label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                    )
                }
            }
        }
        is Field.App -> AppField(label, value, field.optional, onChange)
        is Field.Text, is Field.Pairs, is Field.Variable, is Field.FromDevice, is Field.Number, is Field.Time -> OutlinedTextField(
            value = value.orEmpty(),
            onValueChange = onChange,
            label = { Text(label) },
            singleLine = !(field is Field.Pairs || field is Field.Text && field.multiline),
            isError = !value.isNullOrBlank() && !field.isValid(value),
            // Number keyboards often have no minus key.
            keyboardOptions = if (field is Field.Number && field.range.first >= 0) {
                KeyboardOptions(keyboardType = KeyboardType.Number)
            } else {
                KeyboardOptions.Default
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
            ),
            shape = MaterialTheme.shapes.small,
        )
    }
}
