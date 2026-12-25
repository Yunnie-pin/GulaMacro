package id.gulamacro.ui.editor

import id.gulamacro.core.model.Macro
import id.gulamacro.core.model.flattened

private val NOTIFICATION_CONTENT = Regex("""\{[^{}]*\btrigger\.(title|text)\s*\}""")
private val TEXT_FILTERS = listOf("contains", "excludes")

/** Whether every notification, one-time codes included, may leave the phone, also by way of a variable. */
fun Macro.sendsUnfilteredNotifications(): Boolean {
    val steps = actions.flattened()
    return triggers.any { it.type == "notification" && TEXT_FILTERS.all { key -> it.params[key].isNullOrBlank() } } &&
        steps.any { it.type == "http_request" } &&
        steps.any { it.type in setOf("http_request", "set_variable") && it.params.values.any(NOTIFICATION_CONTENT::containsMatchIn) }
}
