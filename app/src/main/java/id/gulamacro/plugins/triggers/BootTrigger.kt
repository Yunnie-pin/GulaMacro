package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider

/** No params. Fired by BootReceiver once the device has finished booting. */
class BootTrigger : TriggerProvider {
    override val type = "boot"
    override val needsForegroundService = false

    private var configs = emptySet<TriggerConfig>()
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        this.configs = configs
        this.onFire = onFire
    }

    @Synchronized
    override fun stop() {
        configs = emptySet()
        onFire = null
    }

    @Synchronized
    fun onBoot() {
        configs.forEach { onFire?.invoke(it, emptyMap()) }
    }
}
