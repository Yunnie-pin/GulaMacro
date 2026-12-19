package id.gulamacro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.RunDetails
import id.gulamacro.data.LogEntry
import id.gulamacro.ui.catalog.PluginKind
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** What the macro list says about a macro besides its switch: that it runs now, or that its last run went wrong. */
@Composable
fun runStatus(running: Boolean, latest: LogEntry?): String? = when {
    running -> stringResource(R.string.status_running)
    latest?.result is ExecutionResult.Failed -> stringResource(R.string.status_failed, briefTime(latest))
    latest?.result is ExecutionResult.Interrupted -> stringResource(R.string.status_interrupted, briefTime(latest))
    latest?.result is ExecutionResult.Missed -> stringResource(R.string.status_missed, briefTime(latest))
    else -> null
}

@Composable
private fun briefTime(entry: LogEntry) = briefTime(entry.timeMillis, appLocale(), stringResource(R.string.yesterday_at))

/** The trigger in words, or that the user did it. */
@Composable
fun startedBy(details: RunDetails): String =
    details.trigger?.let { configSummary(PluginKind.TRIGGER, it, emptyMap()) } ?: stringResource(R.string.run_by_hand)

@Composable
fun durationText(millis: Long): String = when {
    millis < 1_000 -> stringResource(R.string.duration_ms, millis)
    millis < 60_000 -> stringResource(R.string.duration_sec, millis / 1_000f)
    else -> stringResource(R.string.duration_min, millis / 60_000, millis / 1_000 % 60)
}

/** The outcome of a run as a sentence. */
@Composable
fun describe(result: ExecutionResult): String = when (result) {
    is ExecutionResult.Completed -> stringResource(R.string.result_completed)
    is ExecutionResult.ConstraintsNotMet -> when (val constraint = result.constraint) {
        null -> stringResource(R.string.result_constraints_not_met)
        else -> stringResource(R.string.result_constraint_not_met, configSummary(PluginKind.CONSTRAINT, constraint, emptyMap()))
    }
    is ExecutionResult.Interrupted -> stringResource(R.string.result_interrupted)
    is ExecutionResult.Missed -> stringResource(R.string.result_missed)
    is ExecutionResult.AlreadyRunning -> stringResource(R.string.result_already_running)
    is ExecutionResult.Failed -> stringResource(
        R.string.result_failed,
        configSummary(PluginKind.ACTION, result.actionType, emptyMap()),
        result.reason,
    )
}

/** The language the texts are in. Java's default locale can still be the phone's when the app has its own language. */
@Composable
fun appLocale(): Locale = LocalConfiguration.current.locales[0]

/** The time for today and, put into [yesterdayFormat], for yesterday; only the date for other days. */
fun briefTime(millis: Long, locale: Locale, yesterdayFormat: String, now: ZonedDateTime = ZonedDateTime.now()): String {
    val moment = Instant.ofEpochMilli(millis).atZone(now.zone)
    val time = DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale).format(moment)
    return when (moment.toLocalDate()) {
        now.toLocalDate() -> time
        now.toLocalDate().minusDays(1) -> yesterdayFormat.format(time)
        else -> DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(moment)
    }
}
