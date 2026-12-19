package id.gulamacro.data

import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.RunDetails
import id.gulamacro.core.engine.RunStep
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExecutionLogTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "execution-log.json")
    private var now = 0L
    private val runningFile: File get() = File(folder.root, "running.json")
    private fun log() = ExecutionLog(file, runningFile) { now }

    @Test
    fun `entries are newest first and persisted`() {
        log().apply {
            now = 1
            append(ExecutionResult.Completed("a"))
            now = 2
            append(ExecutionResult.Failed("b", "notify", "boom"))
        }

        assertEquals(
            listOf(
                LogEntry(2, ExecutionResult.Failed("b", "notify", "boom")),
                LogEntry(1, ExecutionResult.Completed("a")),
            ),
            log().entries.value,
        )
    }

    @Test
    fun `clearing empties the log for good`() {
        log().apply {
            append(ExecutionResult.Completed("a"))
            clear()
            assertEquals(emptyList<LogEntry>(), entries.value)
        }

        assertEquals(emptyList<LogEntry>(), log().entries.value)
    }

    @Test
    fun `every result type survives a reload`() {
        val results = listOf(
            ExecutionResult.Completed("a"),
            ExecutionResult.ConstraintsNotMet("a"),
            ExecutionResult.AlreadyRunning("a"),
            ExecutionResult.Failed("a", "notify", "boom"),
            ExecutionResult.Interrupted("a"),
            ExecutionResult.Missed("a"),
        )
        log().apply { results.forEach { append(it) } }

        assertEquals(results.reversed(), log().entries.value.map { it.result })
    }

    @Test
    fun `details are kept, and entries from before them can still be read`() {
        val details = RunDetails("time", 500, listOf(RunStep("if", conditionMet = false), RunStep("notify", depth = 1)))
        now = 2_000
        log().append(ExecutionResult.Completed("a"), details)
        assertEquals(details, log().entries.value.single().details)
        assertEquals(1_500, log().entries.value.single().startMillis)

        file.writeText("""[{"timeMillis":7,"result":{"type":"constraints_not_met","macroId":"a"}}]""")
        assertEquals(listOf(LogEntry(7, ExecutionResult.ConstraintsNotMet("a"))), log().entries.value)
    }

    @Test
    fun `a run that never ended is found at the next start, once and in its place`() {
        log().apply {
            now = 1
            started("a", "time")
            now = 2
            started("b", null)
            append(ExecutionResult.AlreadyRunning("a"))
            now = 3
            append(ExecutionResult.Completed("b"))
        }

        repeat(2) {
            assertEquals(
                listOf(
                    LogEntry(3, ExecutionResult.Completed("b")),
                    LogEntry(2, ExecutionResult.AlreadyRunning("a")),
                    LogEntry(1, ExecutionResult.Interrupted("a"), RunDetails("time")),
                ),
                log().entries.value,
            )
        }
    }

    @Test
    fun `an entry about the past goes to its place`() {
        val log = log()
        now = 5
        log.append(ExecutionResult.Completed("a"))
        log.insert(listOf(LogEntry(2, ExecutionResult.Missed("a"))))

        assertEquals(listOf(5L, 2L), log.entries.value.map { it.timeMillis })
    }

    @Test
    fun `runs that ended leave nothing behind`() {
        log().apply {
            started("a", null)
            append(ExecutionResult.Failed("a", "notify", "boom"))
        }

        assertFalse(runningFile.exists())
    }

    @Test
    fun `an unreadable list of running macros is ignored`() {
        runningFile.writeText("[{")

        assertEquals(emptyList<LogEntry>(), log().entries.value)
    }

    @Test
    fun `keeps only the newest entries`() {
        val log = log()
        repeat(ExecutionLog.MAX_ENTRIES + 1) { i ->
            now = i.toLong()
            log.append(ExecutionResult.Completed("m$i"))
        }

        val entries = log().entries.value
        assertEquals(ExecutionLog.MAX_ENTRIES, entries.size)
        assertEquals("m${ExecutionLog.MAX_ENTRIES}", entries.first().result.macroId)
        assertEquals("m1", entries.last().result.macroId)
    }

    @Test
    fun `a corrupt file starts a fresh log`() {
        file.writeText("garbage")

        assertEquals(emptyList<LogEntry>(), log().entries.value)
    }
}
