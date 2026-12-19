package id.gulamacro.data

import id.gulamacro.core.engine.ExecutionResult
import java.io.File
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

@Serializable
data class LogEntry(val timeMillis: Long, val result: ExecutionResult)

class ExecutionLog(
    private val file: File,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val state = MutableStateFlow(load())

    /** Newest entry first. */
    val entries: StateFlow<List<LogEntry>> = state.asStateFlow()

    @Synchronized
    fun append(result: ExecutionResult) = save((listOf(LogEntry(clock(), result)) + state.value).take(MAX_ENTRIES))

    @Synchronized
    fun clear() = save(emptyList())

    private fun save(updated: List<LogEntry>) {
        file.writeTextAtomically(StorageJson.encodeToString(updated))
        state.value = updated
    }

    // The log is disposable history, so an unreadable file simply starts a fresh log.
    private fun load(): List<LogEntry> {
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
