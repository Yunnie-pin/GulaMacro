package id.gulamacro.plugins.actions

import android.app.NotificationManager
import android.content.Context
import android.media.AudioManager
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireOneOf

/** Params: mode ("normal"/"vibrate"/"silent"). */
class RingerModeAction(context: Context) : ActionExecutor {
    override val type = "ringer_mode"

    private val audio = context.getSystemService(AudioManager::class.java)
    private val notifications = context.getSystemService(NotificationManager::class.java)

    override suspend fun execute(config: ActionConfig) {
        val mode = when (config.params.requireOneOf("mode", setOf("normal", "vibrate", "silent"))) {
            "normal" -> AudioManager.RINGER_MODE_NORMAL
            "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
            else -> AudioManager.RINGER_MODE_SILENT
        }
        // Android only lets apps with Do Not Disturb access switch to or from silent.
        val touchesSilent = mode == AudioManager.RINGER_MODE_SILENT || audio.ringerMode == AudioManager.RINGER_MODE_SILENT
        check(!touchesSilent || notifications.isNotificationPolicyAccessGranted) { "Do Not Disturb access is required" }
        audio.ringerMode = mode
    }
}
