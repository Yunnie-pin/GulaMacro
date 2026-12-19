package id.gulamacro.plugins.actions

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireOneOf

/** Params: button (back/home/recents/notifications/lock). [press] gives false when the phone refuses. */
class GlobalAction(private val press: (Int) -> Boolean) : ActionExecutor {
    override val type = "global_action"

    override suspend fun execute(config: ActionConfig) {
        val button = config.params.requireOneOf("button", BUTTONS.keys)
        check(press(BUTTONS.getValue(button))) { "The phone did not accept '$button'" }
    }

    private companion object {
        // Android 8 refuses "lock" by returning false, which fails the macro with a clear message.
        @SuppressLint("InlinedApi")
        val BUTTONS = mapOf(
            "back" to AccessibilityService.GLOBAL_ACTION_BACK,
            "home" to AccessibilityService.GLOBAL_ACTION_HOME,
            "recents" to AccessibilityService.GLOBAL_ACTION_RECENTS,
            "notifications" to AccessibilityService.GLOBAL_ACTION_NOTIFICATIONS,
            "lock" to AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN,
        )
    }
}
