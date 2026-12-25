package id.gulamacro.plugins.triggers

import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider

/**
 * Params: package (optional = any app), contains (optional), excludes (optional, parts separated by commas). Both texts
 * are matched in title and text, ignoring case.
 * Fed by NotificationWatcher. Contents stay in memory: they must never reach the log or a file from here.
 */
class NotificationTrigger(
    private val now: () -> Long,
    private val appLabel: (String) -> String,
) : TriggerProvider {
    override val type = "notification"

    // The system itself keeps a notification listener bound.
    override val needsForegroundService = false

    private var configs = emptySet<TriggerConfig>()
    private var onFire: ((TriggerConfig, Map<String, String>) -> Unit)? = null
    private val shown = mutableMapOf<String, Content>()
    private val lastSeen = mutableMapOf<Content, Long>()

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
        lastSeen.clear()
    }

    /** [sentAt] is the time of the newest message, or 0 for apps that do not tell it. */
    @Synchronized
    fun onPosted(key: String, packageName: String, title: String, text: String, sentAt: Long = 0) {
        val fire = onFire ?: return
        if (isRepeat(key, Content(packageName, title, text, sentAt))) return
        val matching = configs.filter { it.matches(packageName, title, text) }
        if (matching.isEmpty()) return
        val data = mapOf("app" to appLabel(packageName), "title" to title, "text" to text)
        matching.forEach { fire(it, data) }
    }

    @Synchronized
    fun onRemoved(key: String) {
        shown.remove(key)?.let { lastSeen[it] = now() }
    }

    // Apps often post the same notification again to refresh it, or remove it and show it again at once.
    private fun isRepeat(key: String, content: Content): Boolean {
        val time = now()
        lastSeen.values.removeAll { time - it >= REPOST_MILLIS }
        val refreshed = shown.put(key, content) == content
        val shownAgain = lastSeen.put(content, time) != null
        return refreshed || shownAgain
    }

    private fun TriggerConfig.matches(packageName: String, title: String, text: String): Boolean {
        val wantedPackage = params["package"].orEmpty()
        val unwantedTexts = params["excludes"].orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }
        fun has(part: String) = title.contains(part, ignoreCase = true) || text.contains(part, ignoreCase = true)
        return (wantedPackage.isEmpty() || wantedPackage == packageName) &&
            has(params["contains"].orEmpty()) &&
            unwantedTexts.none(::has)
    }

    private data class Content(val packageName: String, val title: String, val text: String, val sentAt: Long)

    companion object {
        const val REPOST_MILLIS = 2_000L
    }
}
