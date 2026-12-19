package id.gulamacro.plugins.actions

import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireString

/** An item on the screen, with the items inside it. */
interface ScreenItem {
    val packageName: String?
    val labels: List<String>
    val visible: Boolean
    val enabled: Boolean
    val clickable: Boolean
    val children: Sequence<ScreenItem>

    fun click(): Boolean
}

/** Params: package, text. Screen contents are only compared here: they must never reach the log or a file. */
class TapTextAction(private val screen: () -> ScreenItem?) : ActionExecutor {
    override val type = "tap_text"

    override suspend fun execute(config: ActionConfig) {
        val packageName = config.params.requireString("package")
        val text = config.params.requireString("text").trim()
        val root = screen()
        check(root != null && root.packageName == packageName) { "App $packageName is not in front" }
        val target = checkNotNull(root.findTarget(text)) { "Nothing to tap with this text" }
        check(target.click()) { "The app did not accept the tap" }
    }
}

/** The first item labelled [text] or, as a button's text is often an item of its own, the closest clickable one around it. */
private fun ScreenItem.findTarget(text: String, around: ScreenItem? = null): ScreenItem? {
    if (!visible) return null
    val target = if (clickable) this else around
    if (enabled && target?.enabled == true && labels.any { it.trim() == text }) return target
    return children.firstNotNullOfOrNull { it.findTarget(text, target) }
}
