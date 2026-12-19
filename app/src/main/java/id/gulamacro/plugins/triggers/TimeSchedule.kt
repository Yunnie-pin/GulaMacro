package id.gulamacro.plugins.triggers

import id.gulamacro.core.plugin.days
import id.gulamacro.core.plugin.requireInt
import id.gulamacro.core.plugin.requireTime
import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.ChronoUnit

/** Params: time ("HH:mm"), days ("MON,TUE,...", optional = every day). */
fun nextSetTime(after: LocalDateTime, params: Map<String, String>): LocalDateTime =
    nextFireTime(after, params.requireTime("time"), params.days())

val INTERVAL_HOURS = 1..12

/** Params: hours. Counts from midnight, so that 6 means 00:00, 06:00, 12:00 and 18:00. */
fun nextInterval(after: LocalDateTime, params: Map<String, String>): LocalDateTime {
    val hours = params.requireInt("hours", INTERVAL_HOURS)
    var candidate = after.truncatedTo(ChronoUnit.HOURS).plusHours(1)
    while (candidate.hour % hours != 0) candidate = candidate.plusHours(1)
    return candidate
}

/** The first moment strictly after [now] at [time] on one of [days]. */
fun nextFireTime(now: LocalDateTime, time: LocalTime, days: Set<DayOfWeek>): LocalDateTime {
    require(days.isNotEmpty()) { "At least one day is required" }
    var candidate = now.toLocalDate().atTime(time)
    while (candidate <= now || candidate.dayOfWeek !in days) {
        candidate = candidate.plusDays(1)
    }
    return candidate
}
