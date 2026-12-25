package id.gulamacro.service

import org.junit.Assert.assertEquals
import org.junit.Test

class ServiceSwitchTest {

    /** Starts that Android has not delivered yet. Stopping the service while there are any crashes the app. */
    private var pending = 0
    private var lastId = 0
    private var isRunning = false
    private var crashes = 0

    private val switch = ServiceSwitch(
        start = {
            pending++
            lastId++
        },
        stop = { id -> if (id == lastId) bringDown() },
    )

    private fun bringDown() {
        if (pending > 0) crashes++
        isRunning = false
        switch.onDestroyed()
    }

    private fun deliverStart() {
        pending--
        isRunning = true
        switch.onForeground(lastId - pending)
    }

    @Test
    fun `a stop right after the start waits until the service is in the foreground`() {
        switch.set(true)
        switch.set(false)
        assertEquals(0, crashes)

        deliverStart()
        assertEquals(0, crashes)
        assertEquals(false, isRunning)
    }

    @Test
    fun `a stop in a new process leaves the start that Android repeats after a crash alone`() {
        pending = 1
        lastId = 1

        switch.set(false)
        switch.set(true)
        repeat(2) { deliverStart() }

        assertEquals(0, crashes)
        assertEquals(true, isRunning)
    }

    @Test
    fun `quick changes end in the last state asked for`() {
        switch.set(true)
        deliverStart()
        switch.set(false)
        switch.set(true)
        switch.set(true)
        switch.set(false)
        while (pending > 0) deliverStart()

        assertEquals(0, crashes)
        assertEquals(false, isRunning)
    }

    @Test
    fun `a running service stops at once`() {
        switch.set(true)
        deliverStart()
        switch.set(false)

        assertEquals(false, isRunning)
    }
}
