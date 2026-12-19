package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.RunDetails
import id.gulamacro.core.engine.RunStep
import id.gulamacro.data.LogEntry
import id.gulamacro.data.isProblem
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.components.CardIcon
import id.gulamacro.ui.components.GoldButton
import id.gulamacro.ui.components.appLocale
import id.gulamacro.ui.components.configSummary
import id.gulamacro.ui.components.describe
import id.gulamacro.ui.components.durationText
import id.gulamacro.ui.components.startedBy
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** What is known about one run. [onOpenMacro] is null for a deleted macro, [onAskWhy] when there is no failure to explain. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun RunDetailSheet(
    entry: LogEntry,
    name: String,
    onOpenMacro: (() -> Unit)?,
    onAskWhy: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    val locale = appLocale()
    val format = remember(locale) { DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM).withLocale(locale) }
    val missed = entry.result is ExecutionResult.Missed
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(name, style = MaterialTheme.typography.titleLarge)
            Text(
                text = describe(entry.result),
                style = MaterialTheme.typography.bodyMedium,
                color = if (entry.result.isProblem) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            if (entry.result is ExecutionResult.Interrupted) {
                Text(stringResource(R.string.interrupted_hint), style = MaterialTheme.typography.bodySmall)
            }
            if (missed) Text(stringResource(R.string.missed_hint), style = MaterialTheme.typography.bodySmall)
            Column {
                Fact(
                    if (missed) R.string.run_due else R.string.run_started,
                    format.format(Instant.ofEpochMilli(entry.startMillis).atZone(ZoneId.systemDefault())),
                )
                entry.details?.let { details ->
                    if (!missed) Fact(R.string.run_started_by, startedBy(details))
                    details.durationMillis?.let { Fact(R.string.run_duration, durationText(it)) }
                }
            }
            val details = entry.details
            if (details == null) {
                Text(stringResource(R.string.run_no_details), style = MaterialTheme.typography.bodySmall)
            } else if (details.steps.isNotEmpty()) {
                Steps(details, failed = entry.result is ExecutionResult.Failed)
            }
            if (onAskWhy != null) {
                TextButton(onClick = onAskWhy, modifier = Modifier.fillMaxWidth()) { Text(stringResource(R.string.ask_why)) }
            }
            if (onOpenMacro != null) {
                GoldButton(stringResource(R.string.run_open_macro), onOpenMacro, Modifier.fillMaxWidth())
            }
        }
    }
}

@Composable
private fun Fact(label: Int, value: String) = Row(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
    Text(stringResource(label), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
    Text(value, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(2f))
}

@Composable
private fun Steps(details: RunDetails, failed: Boolean) = Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Text(stringResource(R.string.run_steps), style = MaterialTheme.typography.titleMedium)
    details.steps.forEachIndexed { index, step -> Step(step, failed = failed && index == details.steps.lastIndex) }
}

@Composable
private fun Step(step: RunStep, failed: Boolean) = Row(
    modifier = Modifier.padding(start = 20.dp * step.depth),
    verticalAlignment = Alignment.CenterVertically,
) {
    CardIcon(PluginCatalog.find(PluginKind.ACTION, step.type))
    val name = configSummary(PluginKind.ACTION, step.type, emptyMap())
    val branch = step.conditionMet?.let { stringResource(if (it) R.string.branch_yes else R.string.branch_no) }
    Text(
        text = when {
            failed -> stringResource(R.string.run_step_failed, name)
            branch != null -> "$name: $branch"
            else -> name
        },
        style = MaterialTheme.typography.bodyMedium,
        color = if (failed) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
    )
}
