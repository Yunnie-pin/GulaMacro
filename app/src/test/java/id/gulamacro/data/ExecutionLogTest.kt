package id.gulamacro.data

import id.gulamacro.core.engine.ExecutionResult
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ExecutionLogTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "execution-log.json")
    private var now = 0L
    private fun log() = ExecutionLog(file) { now }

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
        )
        log().apply { results.forEach { append(it) } }

        assertEquals(results.reversed(), log().entries.value.map { it.result })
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
