package id.gulamacro.plugins.actions

import android.media.AudioAttributes
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireInt

/** Params: millis (1-5000). */
class VibrateAction(private val vibrate: (millis: Long, usage: Int) -> Unit) : ActionExecutor {
    override val type = "vibrate"

    // Without a usage Android treats this as touch feedback and silently drops it when the user turned that off.
    // Alarm also works in silent mode, where a macro's vibration is most useful.
    override suspend fun execute(config: ActionConfig) =
        vibrate(config.params.requireInt("millis", 1..5000).toLong(), AudioAttributes.USAGE_ALARM)
}
