package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.model.Macro
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.LogEntry
import id.gulamacro.data.MacroRepository
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.appLocale
import id.gulamacro.ui.components.describe
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Sky
import id.gulamacro.ui.theme.Success
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun LogScreen(log: ExecutionLog, repository: MacroRepository, onOpenMacro: (String) -> Unit, onBack: () -> Unit) {
    val entries by log.entries.collectAsState()
    val macros by repository.macros.collectAsState()
    val names = macros.associate { it.id to it.name }
    var macroId by rememberSaveable { mutableStateOf<String?>(null) }
    var failedOnly by rememberSaveable { mutableStateOf(false) }
    val days = remember(entries, macroId, failedOnly) { entries.matching(macroId, failedOnly).byDay(ZoneId.systemDefault()) }
    val locale = appLocale()
    val dayFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM).withLocale(locale) }

    SubScreen(title = stringResource(R.string.execution_log), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (entries.isNotEmpty()) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MacroFilter(macros, names[macroId], modifier = Modifier.weight(1f, fill = false)) { macroId = it }
                        FilterChip(
                            selected = failedOnly,
                            onClick = { failedOnly = !failedOnly },
                            label = { Text(stringResource(R.string.log_failed_only)) },
                        )
                    }
                }
            }
            if (days.isEmpty()) {
                item {
                    Text(
                        stringResource(if (entries.isEmpty()) R.string.log_empty else R.string.log_no_match),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
            days.forEach { (day, dayEntries) ->
                item { Text(dayFormat.format(day), style = MaterialTheme.typography.titleMedium) }
                items(dayEntries) { entry ->
                    val result = entry.result
                    val name = names[result.macroId]
                    AccentCard(
                        accent = accentOf(result),
                        onClick = if (name == null) null else ({ onOpenMacro(result.macroId) }),
                    ) {
                        Column {
                            Text(name ?: stringResource(R.string.unknown_macro), style = MaterialTheme.typography.titleMedium)
                            Text(describe(result), style = MaterialTheme.typography.bodyMedium)
                            Text(
                                text = timeFormat.format(entry.zoned(ZoneId.systemDefault())),
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

/** A chip that opens the list of macros; picking "all" passes null. */
@Composable
private fun MacroFilter(macros: List<Macro>, selected: String?, modifier: Modifier, onPick: (String?) -> Unit) {
    var expanded by remember { mutableStateOf(false) }

    @Composable
    fun Choice(name: String, id: String?) = DropdownMenuItem(
        text = { Text(name) },
        onClick = {
            expanded = false
            onPick(id)
        },
    )

    Box(modifier) {
        FilterChip(
            selected = selected != null,
            onClick = { expanded = true },
            label = {
                Text(selected ?: stringResource(R.string.log_all_macros), maxLines = 1, overflow = TextOverflow.Ellipsis)
            },
            trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
        )
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            Choice(stringResource(R.string.log_all_macros), id = null)
            macros.forEach { Choice(it.name, it.id) }
        }
    }
}

/** Entries of one macro, or of all when [macroId] is null. */
fun List<LogEntry>.matching(macroId: String?, failedOnly: Boolean): List<LogEntry> =
    filter { (macroId == null || it.result.macroId == macroId) && (!failedOnly || it.result is ExecutionResult.Failed) }

fun List<LogEntry>.byDay(zone: ZoneId): Map<LocalDate, List<LogEntry>> = groupBy { it.zoned(zone).toLocalDate() }

private fun LogEntry.zoned(zone: ZoneId) = Instant.ofEpochMilli(timeMillis).atZone(zone)

private fun accentOf(result: ExecutionResult) = when (result) {
    is ExecutionResult.Completed -> Success
    is ExecutionResult.Failed -> Coral
    is ExecutionResult.ConstraintsNotMet, is ExecutionResult.AlreadyRunning -> Sky
}
