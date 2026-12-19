package id.gulamacro.data

import id.gulamacro.core.model.TriggerConfig
import java.io.File
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeParseException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString

@Serializable
private data class Schedule(val config: TriggerConfig, val due: String)

/**
 * Remembers when each time trigger is due, so that a time that passed while the phone was off or the app was stopped
 * is noticed as soon as the trigger is set again.
 */
class ScheduleWatch(
    private val file: File,
    private val now: () -> LocalDateTime = LocalDateTime::now,
    private val onMissed: (config: TriggerConfig, due: LocalDateTime) -> Unit,
) {
    private val dues = load()

    @Synchronized
    fun armed(config: TriggerConfig, due: LocalDateTime) {
        val previous = dues.put(config, due)
        if (previous == due) return
        save()
        if (previous != null && previous < now() - GRACE) onMissed(config, previous)
    }

    @Synchronized
    fun cancelled(config: TriggerConfig) {
        if (dues.remove(config) != null) save()
    }

    private fun save() = file.writeText(StorageJson.encodeToString(dues.map { (config, due) -> Schedule(config, due.toString()) }))

    // Without the file only missed times go unnoticed; the triggers do not depend on it.
    private fun load(): MutableMap<TriggerConfig, LocalDateTime> {
        if (!file.exists()) return mutableMapOf()
        return try {
            StorageJson.decodeFromString<List<Schedule>>(file.readText())
                .associateTo(mutableMapOf()) { it.config to LocalDateTime.parse(it.due) }
        } catch (e: IllegalArgumentException) {
            mutableMapOf()
        } catch (e: DateTimeParseException) {
            mutableMapOf()
        }
    }

    companion object {
        /** A restart of the app close to the due time is not a miss: the alarm itself may have started it. */
        val GRACE: Duration = Duration.ofMinutes(15)
    }
}
