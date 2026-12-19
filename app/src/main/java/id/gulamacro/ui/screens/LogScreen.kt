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
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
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
import id.gulamacro.data.AiConnectionStore
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.LogEntry
import id.gulamacro.data.MacroRepository
import id.gulamacro.data.isProblem
import id.gulamacro.data.report
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.appLocale
import id.gulamacro.ui.components.describe
import id.gulamacro.ui.components.durationText
import id.gulamacro.ui.components.startedBy
import id.gulamacro.ui.editor.NewAssistant
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Sky
import id.gulamacro.ui.theme.Success
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
fun LogScreen(
    log: ExecutionLog,
    repository: MacroRepository,
    aiConnectionStore: AiConnectionStore,
    newAssistant: NewAssistant,
    resumeTick: Int,
    onOpenMacro: (String) -> Unit,
    onOpenPermissions: () -> Unit,
    onBack: () -> Unit,
) {
    val entries by log.entries.collectAsState()
    val macros by repository.macros.collectAsState()
    val names = macros.associate { it.id to it.name }
    var macroId by rememberSaveable { mutableStateOf<String?>(null) }
    var failedOnly by rememberSaveable { mutableStateOf(false) }
    val hasAi by aiConnectionStore.hasConnection.collectAsState()
    var opened by remember { mutableStateOf<LogEntry?>(null) }
    var asked by remember { mutableStateOf<LogEntry?>(null) }
    var sharing by remember { mutableStateOf(false) }
    var unfolded by rememberSaveable { mutableStateOf(emptyList<Long>()) }
    val shown = remember(entries, macroId, failedOnly) { entries.matching(macroId, failedOnly).sortedByDescending { it.startMillis } }
    val days = remember(shown) { shown.byDay(ZoneId.systemDefault()) }
    val report = remember(entries) { entries.report(System.currentTimeMillis()) }
    val locale = appLocale()
    val dayFormat = remember(locale) { DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale) }
    val timeFormat = remember(locale) { DateTimeFormatter.ofLocalizedTime(FormatStyle.MEDIUM).withLocale(locale) }

    val deleted = stringResource(R.string.unknown_macro)
    fun nameOf(entry: LogEntry) = names[entry.result.macroId] ?: deleted

    SubScreen(
        title = stringResource(R.string.execution_log),
        onBack = onBack,
        actions = {
            if (shown.isNotEmpty()) {
                IconButton(onClick = { sharing = true }) { Icon(Icons.Filled.Share, stringResource(R.string.share_log)) }
            }
        },
    ) { padding ->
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
            if (entries.isNotEmpty() && macroId == null && !failedOnly) {
                item { SummaryCard(report, logIsFull = entries.size == ExecutionLog.MAX_ENTRIES) }
                val findings = report.findings.mapNotNull { finding -> macros.find { it.id == finding.macroId }?.let { finding to it } }
                if (findings.isNotEmpty()) {
                    item { Text(stringResource(R.string.needs_attention), style = MaterialTheme.typography.titleMedium) }
                }
                items(findings) { (finding, macro) ->
                    // Permissions may have changed while the app was in the background.
                    key(resumeTick) { FindingCard(finding, macro, onOpenMacro = { onOpenMacro(macro.id) }, onOpenPermissions) }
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
                dayEntries.repeated().forEach { alike ->
                    // The first run of a row stays the same while new ones join it.
                    val key = alike.last().timeMillis
                    if (alike.size > 1) {
                        item {
                            RepeatedCard(alike, nameOf(alike.first()), timeFormat) {
                                unfolded = if (key in unfolded) unfolded - key else unfolded + key
                            }
                        }
                    }
                    if (alike.size == 1 || key in unfolded) {
                        items(alike) { entry ->
                            RunCard(entry, nameOf(entry), timeFormat, Modifier.padding(start = if (alike.size > 1) 20.dp else 0.dp)) {
                                opened = entry
                            }
                        }
                    }
                }
            }
        }
    }

    opened?.let { entry ->
        val id = entry.result.macroId
        RunDetailSheet(
            entry = entry,
            name = nameOf(entry),
            onOpenMacro = if (id in names) ({ onOpenMacro(id) }) else null,
            onAskWhy = if (id in names && entry.result is ExecutionResult.Failed) {
                {
                    opened = null
                    asked = entry
                }
            } else {
                null
            },
            onDismiss = { opened = null },
        )
    }

    asked?.let { entry ->
        macros.find { it.id == entry.result.macroId }?.let { macro ->
            AskWhyDialog(macro, entry, hasAi, newAssistant, onDismiss = { asked = null })
        }
    }

    if (sharing) ShareLogDialog(shown, macros, onDismiss = { sharing = false })
}

@Composable
private fun RunCard(entry: LogEntry, name: String, timeFormat: DateTimeFormatter, modifier: Modifier, onClick: () -> Unit) =
    AccentCard(accent = accentOf(entry.result), modifier = modifier, onClick = onClick) {
        Column {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(describe(entry.result), style = MaterialTheme.typography.bodyMedium)
            val facts = listOfNotNull(
                timeFormat.format(entry.startTime(ZoneId.systemDefault())),
                entry.details?.let { startedBy(it) },
                entry.details?.durationMillis?.let { durationText(it) },
            )
            Text(facts.joinToString(" · "), style = MaterialTheme.typography.bodySmall)
        }
    }

/** One card for runs in a row that ended the same way; a tap shows or hides them. */
@Composable
private fun RepeatedCard(alike: List<LogEntry>, name: String, timeFormat: DateTimeFormatter, onClick: () -> Unit) =
    AccentCard(accent = accentOf(alike.first().result), onClick = onClick) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleMedium)
            Text(describe(alike.first().result), style = MaterialTheme.typography.bodyMedium)
            val (from, to) = listOf(alike.last(), alike.first()).map { timeFormat.format(it.startTime(ZoneId.systemDefault())) }
            Text("$from – $to", style = MaterialTheme.typography.bodySmall)
        }
        Text(
            text = stringResource(R.string.log_times, alike.size),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 12.dp),
        )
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
    filter { (macroId == null || it.result.macroId == macroId) && (!failedOnly || it.result.isProblem) }

fun List<LogEntry>.byDay(zone: ZoneId): Map<LocalDate, List<LogEntry>> = groupBy { it.startTime(zone).toLocalDate() }

/** Puts entries in a row together when the same macro ended in the same way. */
fun List<LogEntry>.repeated(): List<List<LogEntry>> = fold(mutableListOf<MutableList<LogEntry>>()) { groups, entry ->
    val last = groups.lastOrNull()
    if (last?.first()?.result == entry.result) last.add(entry) else groups += mutableListOf(entry)
    groups
}

private fun LogEntry.startTime(zone: ZoneId) = Instant.ofEpochMilli(startMillis).atZone(zone)

private fun accentOf(result: ExecutionResult) = when (result) {
    is ExecutionResult.Completed -> Success
    is ExecutionResult.Failed, is ExecutionResult.Interrupted, is ExecutionResult.Missed -> Coral
    is ExecutionResult.ConstraintsNotMet, is ExecutionResult.AlreadyRunning -> Sky
}
