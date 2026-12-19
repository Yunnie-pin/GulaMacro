package id.gulamacro.data

import id.gulamacro.core.engine.ExecutionResult
import org.junit.Assert.assertEquals
import org.junit.Test

class LogReportTest {

    private val day = 24L * 60 * 60 * 1000
    private val now = 100 * day
    private val done = ExecutionResult.Completed("a")
    private val failed = ExecutionResult.Failed("a", "notify", "no")
    private val unmet = ExecutionResult.ConstraintsNotMet("a", "time_range")
    private val busy = ExecutionResult.AlreadyRunning("a")

    /** The results as a log, the first one being the newest. */
    private fun log(results: List<ExecutionResult>) = results.mapIndexed { i, result -> LogEntry(now - i, result) }

    private fun problems(vararg results: ExecutionResult) = log(results.toList()).report(now).findings.map { it.problem to it.times }

    @Test
    fun `counts the last seven days only`() {
        val results = listOf(done, failed, ExecutionResult.Interrupted("a"), ExecutionResult.Missed("a"), unmet, busy)
        val report = (log(results) + LogEntry(now - 8 * day, done)).report(now)

        assertEquals(listOf(1, 3, 2), listOf(report.completed, report.failed, report.skipped))
    }

    @Test
    fun `the same failure twice needs attention until the macro works again`() {
        assertEquals(listOf(Problem.FAILING to 2), problems(failed, busy, failed))
        assertEquals(emptyList<Any>(), problems(failed))
        assertEquals(emptyList<Any>(), problems(failed, failed.copy(reason = "other")))
        assertEquals(emptyList<Any>(), problems(done, failed, failed))
    }

    @Test
    fun `one missed time counts, a single interruption does not`() {
        assertEquals(listOf(Problem.MISSED to 1), problems(done, ExecutionResult.Missed("a"), ExecutionResult.Interrupted("a")))
        assertEquals(listOf(Problem.INTERRUPTED to 2), problems(done, ExecutionResult.Interrupted("a"), ExecutionResult.Interrupted("a")))
    }

    @Test
    fun `skipping needs attention when it is often busy or never allowed`() {
        assertEquals(listOf(Problem.BUSY to 5), problems(done, *Array(5) { busy }))
        assertEquals(emptyList<Any>(), problems(done, *Array(4) { busy }))
        assertEquals(listOf(Problem.NEVER_ALLOWED to 10), problems(*Array(10) { unmet }))
        assertEquals(emptyList<Any>(), problems(done, *Array(10) { unmet }))
    }

    @Test
    fun `macros are judged apart, with the worst problem first`() {
        val other = ExecutionResult.Failed("b", "notify", "no")
        val findings = log(List(5) { busy } + other + failed + other).report(now).findings

        assertEquals(listOf("b" to Problem.FAILING, "a" to Problem.BUSY), findings.map { it.macroId to it.problem })
    }
}
