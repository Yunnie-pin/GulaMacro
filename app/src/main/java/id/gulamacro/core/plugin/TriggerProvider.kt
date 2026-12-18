package id.gulamacro.core.plugin

import id.gulamacro.core.model.TriggerConfig

interface TriggerProvider {
    val type: String

    /** True when the provider can only listen while the app process is kept alive by a foreground service. */
    val needsForegroundService: Boolean

    /** Calls [onFire] with the matching config each time one of [configs] occurs. */
    fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig) -> Unit)

    fun stop()
}
