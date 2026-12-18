package id.gulamacro.plugins.triggers

import java.time.DayOfWeek
import java.time.LocalDateTime
import java.time.LocalTime

/** The first moment strictly after [now] at [time] on one of [days]. */
fun nextFireTime(now: LocalDateTime, time: LocalTime, days: Set<DayOfWeek>): LocalDateTime {
    require(days.isNotEmpty()) { "At least one day is required" }
    var candidate = now.toLocalDate().atTime(time)
    while (candidate <= now || candidate.dayOfWeek !in days) {
        candidate = candidate.plusDays(1)
    }
    return candidate
}
