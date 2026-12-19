package id.gulamacro.ui.catalog

import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.RunDetails
import id.gulamacro.core.engine.RunStep
import id.gulamacro.core.model.Macro
import id.gulamacro.data.LogEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Enough to see a pattern, and short enough for a chat or a bug report. */
internal const val MAX_SHARED = 100

private val TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
private val LINK = Regex("\\w+://\\S+")

/**
 * The newest entries as text for other people: in English with the app's own type names, so that it reads the same on
 * every phone. Macros get a number for their name, and private values are hidden.
 */
internal fun logText(entries: List<LogEntry>, macros: List<Macro>, zone: ZoneId): String {
    val shared = entries.take(MAX_SHARED)
    val ids = shared.map { it.result.macroId }.distinct()
    val values = macros.filter { it.id in ids }.associate { it.id to PrivateValues(it) }
    return shared.joinToString("\n") { entry ->
        val id = entry.result.macroId
        "${TIME.format(Instant.ofEpochMilli(entry.startMillis).atZone(zone))} | Macro ${ids.indexOf(id) + 1} | ${runText(entry, values[id])}"
    }
}

/** How a run went. Without the [values] of its macro nobody can tell what in a failure is private, so it is left out. */
internal fun runText(entry: LogEntry, values: PrivateValues?): String =
    (listOf(resultText(entry.result, values)) + entry.details?.let(::detailTexts).orEmpty()).joinToString(" | ")

private fun resultText(result: ExecutionResult, values: PrivateValues?) = when (result) {
    is ExecutionResult.Completed -> "completed"
    is ExecutionResult.ConstraintsNotMet -> "skipped, constraint not met: ${result.constraint ?: "unknown"}"
    is ExecutionResult.AlreadyRunning -> "skipped, already running"
    is ExecutionResult.Interrupted -> "interrupted, the app was stopped"
    is ExecutionResult.Missed -> "missed, the phone was off or the app was stopped"
    is ExecutionResult.Failed -> {
        val reason = values?.hide(result.reason)?.replace(LINK, "[link]") ?: "[hidden]"
        "failed at ${result.actionType}: $reason"
    }
}

private fun detailTexts(details: RunDetails) = listOfNotNull(
    "trigger: ${details.trigger ?: "started by hand"}",
    details.durationMillis?.let { "$it ms" },
    details.steps.takeIf { it.isNotEmpty() }?.joinToString(" > ", prefix = "steps: ", transform = ::stepText),
)

private fun stepText(step: RunStep) = when (step.conditionMet) {
    null -> step.type
    true -> "${step.type} (yes)"
    false -> "${step.type} (no)"
}
