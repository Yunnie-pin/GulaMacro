package id.gulamacro.core.engine

import id.gulamacro.core.model.Macro

/** Keeps the triggers, and the foreground service that keeps them and long waits alive, in step with the macros. */
class Automation(
    private val registry: TriggerRegistry,
    private val hasLocation: () -> Boolean,
    private val setServiceRunning: (Boolean) -> Unit,
) {
    private var hadLocation = hasLocation()
    private var waits = 0

    /** While [paused] nothing listens, but every macro keeps its own switch. */
    @Synchronized
    fun apply(macros: List<Macro>, paused: Boolean = false) {
        registry.sync(if (paused) emptyList() else macros)
        updateService()
    }

    /** Without the service, Android takes away the right to stay awake about a minute after the trigger. */
    @Synchronized
    fun onWaiting(waiting: Boolean) {
        waits += if (waiting) 1 else -1
        updateService()
    }

    /** Retries what Android refuses in the background or without permission. Call it when the app comes to the front. */
    @Synchronized
    fun onResume() {
        val hasLocation = hasLocation()
        if (hasLocation && !hadLocation) registry.restart()
        hadLocation = hasLocation
        updateService()
    }

    private fun updateService() = setServiceRunning(registry.needsForegroundService || waits > 0)
}
