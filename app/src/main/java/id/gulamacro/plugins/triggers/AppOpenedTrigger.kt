package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Params: package, state (opened/closed). Fed by ScreenService; an app is closed once another one is in front. */
class AppOpenedTrigger(
    private val scope: CoroutineScope,
    private val appLabel: (String) -> String,
) : TriggerProvider {
    override val type = "app_opened"

    // The system itself keeps an accessibility service bound.
    override val needsForegroundService = false

    private var configs = emptySet<TriggerConfig>()
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null

    // Followed even while stopped, so that a macro turned on later does not fire for the app already in front.
    private var front: String? = null
    private var settling: Job? = null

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

    /** Sets the app in front without firing, or null when it is unknown. */
    @Synchronized
    fun reset(packageName: String?) {
        settling?.cancel()
        front = packageName
    }

    /** Waits a moment first: while the phone switches apps, for example to the recent apps, the old one may report again. */
    @Synchronized
    fun onFront(packageName: String) {
        settling?.cancel()
        settling = scope.launch {
            delay(SETTLE_MILLIS)
            settle(packageName)
        }
    }

    @Synchronized
    private fun settle(packageName: String) {
        val previous = front
        if (packageName == previous) return
        front = packageName
        if (previous != null) fire(previous, "closed")
        fire(packageName, "opened")
    }

    private fun fire(packageName: String, state: String) {
        configs.filter { it.params["package"] == packageName && it.params["state"] == state }.forEach {
            onFire?.invoke(it, mapOf("app" to appLabel(packageName), "state" to state))
        }
    }

    private companion object {
        const val SETTLE_MILLIS = 500L
    }
}
