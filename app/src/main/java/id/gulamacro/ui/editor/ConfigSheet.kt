package id.gulamacro.ui.editor

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.GulaTextField
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.TextStyle

/** The settings of one step or variable, above the keyboard while typing. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConfigSheet(
    spec: PluginSpec,
    initial: Map<String, String>,
    variableNames: List<String>,
    triggerValues: List<String>,
    onConfirm: (Map<String, String>) -> Unit,
    onDismiss: () -> Unit,
) {
    val values = remember { mutableStateMapOf<String, String>().apply { putAll(initial) } }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    ) {
        Column(
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp).imePadding(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CardIcon(spec)
                Text(stringResource(spec.name), style = MaterialTheme.typography.titleLarge)
            }
            Column(
                modifier = Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()),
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
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) }
                GoldButton(
                    text = stringResource(R.string.done),
                    enabled = spec.isValid(values),
                    onClick = { onConfirm(values.filterValues { it.isNotBlank() }) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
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
) = GulaTextField(
    value = value,
    onValueChange = onChange,
    label = label,
    modifier = Modifier.fillMaxWidth(),
    isError = isError,
    singleLine = singleLine,
    keyboardOptions = if (digitsOnly) KeyboardOptions(keyboardType = KeyboardType.Number) else KeyboardOptions.Default,
)
