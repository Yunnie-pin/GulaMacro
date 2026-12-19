package id.gulamacro.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import id.gulamacro.R
import id.gulamacro.core.model.Macro
import id.gulamacro.data.ExecutionLog
import id.gulamacro.data.Finding
import id.gulamacro.data.LogReport
import id.gulamacro.data.Problem
import id.gulamacro.ui.catalog.PluginCatalog
import id.gulamacro.ui.catalog.deviceOemBrand
import id.gulamacro.ui.catalog.isGranted
import id.gulamacro.ui.components.AccentCard
import id.gulamacro.ui.components.describe
import id.gulamacro.ui.theme.Coral

/** How many runs went well, failed or were skipped. [logIsFull] tells that older runs of these days may be gone. */
@Composable
internal fun SummaryCard(report: LogReport, logIsFull: Boolean) = AccentCard(accent = null) {
    Column {
        Text(stringResource(R.string.report_title), style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp)) {
            Count(report.completed, R.string.report_completed, Modifier.weight(1f))
            Count(report.failed, R.string.report_failed, Modifier.weight(1f))
            Count(report.skipped, R.string.report_skipped, Modifier.weight(1f))
        }
        if (logIsFull) {
            Text(
                text = stringResource(R.string.report_log_full, ExecutionLog.MAX_ENTRIES),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp),
            )
        }
    }
}

@Composable
private fun Count(count: Int, label: Int, modifier: Modifier) = Column(modifier.semantics(mergeDescendants = true) {}) {
    Text(count.toString(), style = MaterialTheme.typography.titleLarge)
    Text(stringResource(label), style = MaterialTheme.typography.bodySmall)
}

/** A problem of [macro] with the button that leads to where it can be solved. */
@Composable
internal fun FindingCard(finding: Finding, macro: Macro, onOpenMacro: () -> Unit, onOpenPermissions: () -> Unit) {
    val toPermissions = when (finding.problem) {
        Problem.MISSED, Problem.INTERRUPTED -> true
        Problem.FAILING -> lacksPermission(macro)
        Problem.BUSY, Problem.NEVER_ALLOWED -> false
    }
    AccentCard(accent = Coral) {
        Column(Modifier.weight(1f)) {
            val times = stringResource(R.string.log_times, finding.times)
            Text("${macro.name} · $times", style = MaterialTheme.typography.titleMedium)
            Text(describe(finding.latest.result), style = MaterialTheme.typography.bodyMedium)
            Text(stringResource(adviceOn(finding.problem, toPermissions)), style = MaterialTheme.typography.bodySmall)
        }
        TextButton(onClick = if (toPermissions) onOpenPermissions else onOpenMacro) {
            Text(stringResource(if (toPermissions) R.string.permissions else R.string.open))
        }
    }
}

private fun adviceOn(problem: Problem, lacksPermission: Boolean) = when (problem) {
    Problem.FAILING -> if (lacksPermission) R.string.advice_permission else R.string.advice_failing
    Problem.MISSED, Problem.INTERRUPTED -> R.string.advice_stopped
    Problem.BUSY -> R.string.advice_busy
    Problem.NEVER_ALLOWED -> R.string.advice_never_allowed
}

/** Only what the actions need: a failed run got past its trigger. */
@Composable
private fun lacksPermission(macro: Macro): Boolean {
    val context = LocalContext.current
    return PluginCatalog.requirementsOf(listOf(macro.copy(enabled = false)), setOf(macro.id), deviceOemBrand)
        .any { !it.isGranted(context) }
}
