package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.MacroRepository
import id.gulamacro.ui.catalog.PluginKind
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.configSummary
import id.gulamacro.ui.theme.Coral
import id.gulamacro.ui.theme.Sky
import id.gulamacro.ui.theme.Success
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

private val timeFormat = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.SHORT)

@Composable
fun LogScreen(log: ExecutionLog, repository: MacroRepository, onBack: () -> Unit) {
    val entries by log.entries.collectAsState()
    val macros by repository.macros.collectAsState()
    val names = macros.associate { it.id to it.name }

    SubScreen(title = stringResource(R.string.execution_log), onBack = onBack) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (entries.isEmpty()) {
                item { Text(stringResource(R.string.log_empty), style = MaterialTheme.typography.bodyMedium) }
            }
            items(entries) { entry ->
                val result = entry.result
                AccentCard(accent = accentOf(result)) {
                    Column {
                        Text(
                            text = names[result.macroId] ?: stringResource(R.string.unknown_macro),
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(describe(result), style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = timeFormat.format(Instant.ofEpochMilli(entry.timeMillis).atZone(ZoneId.systemDefault())),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }
        }
    }
}

private fun accentOf(result: ExecutionResult) = when (result) {
    is ExecutionResult.Completed -> Success
    is ExecutionResult.Failed -> Coral
    is ExecutionResult.ConstraintsNotMet, is ExecutionResult.AlreadyRunning -> Sky
}

@Composable
private fun describe(result: ExecutionResult): String = when (result) {
    is ExecutionResult.Completed -> stringResource(R.string.result_completed)
    is ExecutionResult.ConstraintsNotMet -> stringResource(R.string.result_constraints_not_met)
    is ExecutionResult.AlreadyRunning -> stringResource(R.string.result_already_running)
    is ExecutionResult.Failed -> stringResource(
        R.string.result_failed,
        configSummary(PluginKind.ACTION, result.actionType, emptyMap()),
        result.reason,
    )
}
