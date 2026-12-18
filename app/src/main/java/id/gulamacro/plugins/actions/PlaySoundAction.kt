package id.gulamacro.plugins.actions

import android.content.Context
import android.media.RingtoneManager
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor

/** No params: plays the default notification sound. */
class PlaySoundAction(private val context: Context) : ActionExecutor {
    override val type = "play_sound"

    override suspend fun execute(config: ActionConfig) {
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val ringtone = checkNotNull(RingtoneManager.getRingtone(context, uri)) { "No notification sound available" }
        ringtone.play()
    }
}
