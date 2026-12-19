package id.gulamacro.ui.catalog

import id.gulamacro.core.engine.ExecutionResult
import id.gulamacro.core.engine.RunDetails
import id.gulamacro.core.engine.RunStep
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.data.LogEntry
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class LogTextTest {

    private val zone = ZoneId.of("UTC")
    private val macro = Macro(
        id = "m1",
        name = "Secret name",
        triggers = listOf(TriggerConfig("wifi_network", mapOf("ssid" to "secret network", "state" to "connected"))),
        actions = listOf(ActionConfig("http_request", mapOf("method" to "GET", "url" to "https://example.com/secret"))),
    )

    private fun failed(reason: String, id: String = "m1") = LogEntry(0, ExecutionResult.Failed(id, "http_request", reason))

    @Test
    fun `tells when, what and how without the macro's name`() {
        val steps = listOf(RunStep("if", conditionMet = true), RunStep("notify", depth = 1))
        val entries = listOf(
            LogEntry(62_000, ExecutionResult.Completed("m1"), RunDetails("wifi_network", 2_000, steps)),
            LogEntry(50_000, ExecutionResult.ConstraintsNotMet("m2", "time_range"), RunDetails()),
            LogEntry(40_000, ExecutionResult.AlreadyRunning("m1")),
        )

        assertEquals(
            """
            1970-01-01 00:01:00 | Macro 1 | completed | trigger: wifi_network | 2000 ms | steps: if (yes) > notify
            1970-01-01 00:00:50 | Macro 2 | skipped, constraint not met: time_range | trigger: started by hand
            1970-01-01 00:00:40 | Macro 1 | skipped, already running
            """.trimIndent(),
            logText(entries, listOf(macro), zone),
        )
    }

    @Test
    fun `private values and links in a failure are hidden`() {
        val text = logText(
            listOf(failed("No secret network"), failed("Bad https://other.com/secret?key=1 here"), failed("https://example.com/secret")),
            listOf(macro),
            zone,
        )

        assertFalse(text, "secret" in text.lowercase() || "other.com" in text)
    }

    @Test
    fun `the reason of a deleted macro is left out`() {
        val text = logText(listOf(failed("secret", id = "gone")), listOf(macro), zone)

        assertEquals("1970-01-01 00:00:00 | Macro 1 | failed at http_request: [hidden]", text)
    }

    @Test
    fun `only the newest entries are shared`() {
        val text = logText(List(MAX_SHARED + 5) { LogEntry(0, ExecutionResult.Completed("m1")) }, emptyList(), zone)

        assertEquals(MAX_SHARED, text.lines().size)
    }
}
