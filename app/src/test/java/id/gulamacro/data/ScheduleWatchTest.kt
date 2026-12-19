package id.gulamacro.data

import id.gulamacro.core.model.TriggerConfig
import java.io.File
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class ScheduleWatchTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val file: File get() = File(folder.root, "schedules.json")
    private val config = TriggerConfig("time", mapOf("time" to "22:00"))
    private val due = LocalDateTime.of(2026, 12, 19, 22, 0)
    private var now = due.minusHours(1)
    private val missed = mutableListOf<LocalDateTime>()
    private fun watch() = ScheduleWatch(file, { now }) { _, due -> missed += due }

    @Test
    fun `a time that passed while the app was gone is missed, once`() {
        watch().armed(config, due)
        now = due.plusHours(3)

        repeat(2) { watch().armed(config, due.plusDays(1)) }

        assertEquals(listOf(due), missed)
    }

    @Test
    fun `a trigger that fired on time, or started the app itself, is not missed`() {
        watch().armed(config, due)
        now = due.plusMinutes(6)
        watch().armed(config, due.plusDays(1))

        assertEquals(emptyList<LocalDateTime>(), missed)
    }

    @Test
    fun `a trigger that was turned off meanwhile is not missed`() {
        watch().apply {
            armed(config, due)
            cancelled(config)
        }
        now = due.plusDays(2)
        watch().armed(config, due.plusDays(3))

        assertEquals(emptyList<LocalDateTime>(), missed)
    }

    @Test
    fun `an unreadable file is ignored`() {
        listOf("[{", """[{"config":{"type":"time"},"due":"soon"}]""").forEach {
            file.writeText(it)
            watch().armed(config, due)
        }

        assertEquals(emptyList<LocalDateTime>(), missed)
    }
}
