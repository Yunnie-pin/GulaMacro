package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider

/**
 * Params: package (optional = any app), contains (optional, matched in title and text, ignoring case).
 * Fed by NotificationWatcher. Contents stay in memory: they must never reach the log or a file from here.
 */
class NotificationTrigger(private val appLabel: (String) -> String) : TriggerProvider {
    override val type = "notification"

    // The system itself keeps a notification listener bound.
    override val needsForegroundService = false

    private var configs = emptySet<TriggerConfig>()
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null
    private val shown = mutableMapOf<String, Pair<String, String>>()

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        this.configs = configs
        this.onFire = onFire
    }

    @Synchronized
    override fun stop() {
        configs = emptySet()
        onFire = null
        shown.clear()
    }

    @Synchronized
    fun onPosted(key: String, packageName: String, title: String, text: String) {
        val fire = onFire ?: return
        // Apps often post the same notification again just to refresh it.
        if (shown.put(key, title to text) == title to text) return
        val matching = configs.filter { it.matches(packageName, title, text) }
        if (matching.isEmpty()) return
        val data = mapOf("app" to appLabel(packageName), "title" to title, "text" to text)
        matching.forEach { fire(it, data) }
    }

    @Synchronized
    fun onRemoved(key: String) {
        shown.remove(key)
    }

    private fun TriggerConfig.matches(packageName: String, title: String, text: String): Boolean {
        val wantedPackage = params["package"].orEmpty()
        val wantedText = params["contains"].orEmpty()
        return (wantedPackage.isEmpty() || wantedPackage == packageName) &&
            (title.contains(wantedText, ignoreCase = true) || text.contains(wantedText, ignoreCase = true))
    }
}
