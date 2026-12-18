package id.gulamacro.core.engine

import id.gulamacro.core.model.Macro

/** Keeps the triggers, and the foreground service that keeps them alive, in step with the macros. */
class Automation(
    private val registry: TriggerRegistry,
    private val hasLocation: () -> Boolean,
    private val setServiceRunning: (Boolean) -> Unit,
) {
    private var hadLocation = hasLocation()

    @Synchronized
    fun apply(macros: List<Macro>) {
        registry.sync(macros)
        setServiceRunning(registry.needsForegroundService)
    }

    /** Retries what Android refuses in the background or without permission. Call it when the app comes to the front. */
    @Synchronized
    fun onResume() {
        val hasLocation = hasLocation()
        if (hasLocation && !hadLocation) registry.restart()
        hadLocation = hasLocation
        setServiceRunning(registry.needsForegroundService)
    }
}
