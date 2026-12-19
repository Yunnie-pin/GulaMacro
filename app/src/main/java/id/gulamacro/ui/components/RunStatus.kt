package id.gulamacro.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import id.gulamacro.R
import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.data.LogEntry
import id.gulamacro.ui.catalog.PluginKind
import java.time.Instant
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** What a macro did last, in words, because the card's accent color alone is easy to miss; null when it never ran. */
@Composable
fun runStatus(running: Boolean, latest: LogEntry?): String? {
    if (running) return stringResource(R.string.status_running)
    if (latest == null) return null
    val label = when (latest.result) {
        is ExecutionResult.Completed -> R.string.status_completed
        is ExecutionResult.Failed -> R.string.status_failed
        is ExecutionResult.ConstraintsNotMet, is ExecutionResult.AlreadyRunning -> R.string.status_skipped
    }
    return stringResource(label, briefTime(latest.timeMillis, appLocale(), stringResource(R.string.yesterday_at)))
}

/** The outcome of a run as a sentence. */
@Composable
fun describe(result: ExecutionResult): String = when (result) {
    is ExecutionResult.Completed -> stringResource(R.string.result_completed)
    is ExecutionResult.ConstraintsNotMet -> stringResource(R.string.result_constraints_not_met)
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
