package id.gulamacro.core.engine

import id.gulamacro.core.model.Macro

/** Keeps the triggers, and the foreground service that keeps them and long delays alive, in step with the macros. */
class Automation(
    private val registry: TriggerRegistry,
    private val hasLocation: () -> Boolean,
    private val setServiceRunning: (Boolean) -> Unit,
) {
    private var hadLocation = hasLocation()
    private var delays = 0

    @Synchronized
    fun apply(macros: List<Macro>) {
        registry.sync(macros)
        updateService()
    }

    /** Without the service, Android takes away the right to stay awake about a minute after the trigger. */
    @Synchronized
    fun onDelay(running: Boolean) {
        delays += if (running) 1 else -1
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

    private fun updateService() = setServiceRunning(registry.needsForegroundService || delays > 0)
}
