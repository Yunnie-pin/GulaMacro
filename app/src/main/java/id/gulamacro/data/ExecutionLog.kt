package id.gulamacro.data

import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.RunDetails
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

/** [timeMillis] is when the run ended. Entries from before there were [details] have none. */
@Serializable
data class LogEntry(val timeMillis: Long, val result: ExecutionResult, val details: RunDetails? = null) {
    val startMillis: Long get() = timeMillis - (details?.durationMillis ?: 0)
}

@Serializable
private data class StartedRun(val macroId: String, val trigger: String?, val timeMillis: Long)

class ExecutionLog(
    private val file: File,
    /** Holds the runs that have not ended. What is left in it at the next start was interrupted. */
    private val runningFile: File,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private var running = emptyList<StartedRun>()
    private val state = MutableStateFlow(load<LogEntry>(file))

    /** Newest entry first. */
    val entries: StateFlow<List<LogEntry>> = state.asStateFlow()

    init {
        val interrupted = load<StartedRun>(runningFile)
        if (interrupted.isNotEmpty()) {
            insert(interrupted.map { LogEntry(it.timeMillis, ExecutionResult.Interrupted(it.macroId), RunDetails(it.trigger)) })
        }
        runningFile.delete()
    }

    @Synchronized
    fun started(macroId: String, trigger: String?) {
        running += StartedRun(macroId, trigger, clock())
        saveRunning()
    }

    @Synchronized
    fun append(result: ExecutionResult, details: RunDetails? = null) {
        save(listOf(LogEntry(clock(), result, details)) + state.value)
        if (result is ExecutionResult.Completed || result is ExecutionResult.Failed) {
            running = running.filterNot { it.macroId == result.macroId }
            saveRunning()
        }
    }

    /** Puts entries about the past in their place. */
    @Synchronized
    fun insert(added: List<LogEntry>) = save((added + state.value).sortedByDescending { it.timeMillis })

    @Synchronized
    fun clear() = save(emptyList())

    private fun save(entries: List<LogEntry>) {
        val updated = entries.take(MAX_ENTRIES)
        file.writeTextAtomically(StorageJson.encodeToString(updated))
        state.value = updated
    }

    // A plain write is enough to outlive the app's process, and much cheaper than an atomic one for every run.
    private fun saveRunning() {
        if (running.isEmpty()) runningFile.delete() else runningFile.writeText(StorageJson.encodeToString(running))
    }

    // The log is disposable history, so an unreadable file simply starts afresh.
    private inline fun <reified T> load(file: File): List<T> {
        if (!file.exists()) return emptyList()
        return try {
            StorageJson.decodeFromString(file.readText())
        } catch (e: SerializationException) {
            emptyList()
        } catch (e: IllegalArgumentException) {
            emptyList()
        }
    }

    companion object {
        const val MAX_ENTRIES = 500
    }
}
