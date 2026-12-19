package id.gulamacro.data

import id.gulamacro.core.engine.ExecutionResult

/** What went wrong with a macro, worst first. */
enum class Problem { FAILING, MISSED, INTERRUPTED, BUSY, NEVER_ALLOWED }

/** A [problem] one macro had [times] times; [latest] is the newest example. */
data class Finding(val problem: Problem, val times: Int, val latest: LogEntry) {
    val macroId: String get() = latest.result.macroId
}

data class LogReport(val completed: Int, val failed: Int, val skipped: Int, val findings: List<Finding>)

val ExecutionResult.isProblem: Boolean
    get() = this is ExecutionResult.Failed || this is ExecutionResult.Interrupted || this is ExecutionResult.Missed

private val ExecutionResult.isSkip: Boolean
    get() = this is ExecutionResult.ConstraintsNotMet || this is ExecutionResult.AlreadyRunning

const val REPORT_DAYS = 7
private const val REPORT_MILLIS = REPORT_DAYS * 24L * 60 * 60 * 1000

/** Sums up the last [REPORT_DAYS] days of a log that has its newest entry first. */
fun List<LogEntry>.report(now: Long): LogReport {
    val recent = filter { it.timeMillis > now - REPORT_MILLIS }
    return LogReport(
        completed = recent.count { it.result is ExecutionResult.Completed },
        failed = recent.count { it.result.isProblem },
        skipped = recent.count { it.result.isSkip },
        findings = recent.groupBy { it.result.macroId }.values
            .flatMap(::findingsOf)
            .sortedWith(compareBy<Finding> { it.problem }.thenByDescending { it.times }),
    )
}

private fun findingsOf(entries: List<LogEntry>): List<Finding> {
    fun finding(problem: Problem, atLeast: Int, matches: (ExecutionResult) -> Boolean): Finding? {
        val found = entries.filter { matches(it.result) }
        return if (found.size >= atLeast) Finding(problem, found.size, found.first()) else null
    }

    // A failure counts only while it lasts: once the macro works again there is nothing left to do.
    val lastEnd = entries.map { it.result }.firstOrNull { it is ExecutionResult.Completed || it is ExecutionResult.Failed }
    // Skipping is what constraints are for. It is suspicious only when nothing else ever happens.
    val onlySkipped = entries.all { it.result is ExecutionResult.ConstraintsNotMet }
    return listOfNotNull(
        if (lastEnd is ExecutionResult.Failed) finding(Problem.FAILING, atLeast = 2) { it == lastEnd } else null,
        finding(Problem.MISSED, atLeast = 1) { it is ExecutionResult.Missed },
        finding(Problem.INTERRUPTED, atLeast = 2) { it is ExecutionResult.Interrupted },
        finding(Problem.BUSY, atLeast = 5) { it is ExecutionResult.AlreadyRunning },
        if (onlySkipped) finding(Problem.NEVER_ALLOWED, atLeast = 10) { true } else null,
    )
}
