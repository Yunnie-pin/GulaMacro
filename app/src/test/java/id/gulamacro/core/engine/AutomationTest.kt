package id.gulamacro.core.engine

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.TriggerConfig
import org.junit.Assert.assertEquals
import org.junit.Test

class AutomationTest {

    private val location = FakeTriggerProvider("location", needsForegroundService = true)
    private val serviceRequests = mutableListOf<Boolean>()
    private var hasLocation = false
    private val automation = Automation(
        registry = TriggerRegistry(mapOf(location.type to location)) { _, _ -> },
        hasLocation = { hasLocation },
        setServiceRunning = serviceRequests::add,
    )
    private val macro = Macro("id", "name", true, listOf(TriggerConfig("location")), actions = listOf(ActionConfig("notify")))

    @Test
    fun `asks for the service again when the app opens, because Android may have refused it in the background`() {
        automation.apply(listOf(macro))
        automation.onResume()

        assertEquals(listOf(true, true), serviceRequests)
    }

    @Test
    fun `opening the app does not start a service nothing needs`() {
        automation.apply(emptyList())
        automation.onResume()

        assertEquals(listOf(false, false), serviceRequests)
    }

    @Test
    fun `pausing stops every trigger and the service, and resuming brings them back`() {
        automation.apply(listOf(macro))
        automation.apply(listOf(macro), paused = true)
        assertEquals(listOf("start", "stop"), location.calls)
        assertEquals(false, serviceRequests.last())

        automation.apply(listOf(macro))
        assertEquals(listOf("start", "stop", "start"), location.calls)
        assertEquals(true, serviceRequests.last())
    }

    @Test
    fun `a wait needs the service, also when no trigger does`() {
        automation.apply(emptyList())
        automation.onWaiting(true)
        automation.onWaiting(true)
        automation.onWaiting(false)
        assertEquals(true, serviceRequests.last())

        automation.onWaiting(false)
        assertEquals(false, serviceRequests.last())
    }

    @Test
    fun `the end of a wait leaves the service to the triggers that need it`() {
        automation.apply(listOf(macro))
        automation.onWaiting(true)
        automation.onWaiting(false)

        assertEquals(true, serviceRequests.last())
    }

    @Test
    fun `restarts triggers once, when location access was granted`() {
        automation.apply(listOf(macro))
        automation.onResume()
        hasLocation = true
        automation.onResume()
        automation.onResume()

        assertEquals(listOf("start", "stop", "start"), location.calls)
    }
}
