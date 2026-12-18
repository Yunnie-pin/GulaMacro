package id.gulamacro.plugins.actions

import android.content.Context
import android.provider.Settings
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireInt

/** Params: percent (0-100). Turns adaptive brightness off so the level sticks. */
class BrightnessAction(private val context: Context) : ActionExecutor {
    override val type = "brightness"

    override suspend fun execute(config: ActionConfig) {
        val percent = config.params.requireInt("percent", 0..100)
        check(Settings.System.canWrite(context)) { "Modify system settings permission is required" }
        val resolver = context.contentResolver
        Settings.System.putInt(
            resolver,
            Settings.System.SCREEN_BRIGHTNESS_MODE,
            Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL,
        )
        Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, percent * MAX_BRIGHTNESS / 100)
    }

    private companion object {
        const val MAX_BRIGHTNESS = 255
    }
}
