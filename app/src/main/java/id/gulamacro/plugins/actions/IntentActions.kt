package id.gulamacro.plugins.actions

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requirePairs
import id.gulamacro.core.plugin.requireString

// Intents may hold private texts, and the platform's exceptions quote them, so failures get their own words.

/** Params: action, package (optional), extras (optional, "name=value" lines). */
class SendBroadcastAction(private val context: Context) : ActionExecutor {
    override val type = "send_broadcast"

    override suspend fun execute(config: ActionConfig) {
        val intent = config.params.toIntent(config.params.requireString("action").trim())
        try {
            context.sendBroadcast(intent)
        } catch (e: SecurityException) {
            error("Only Android itself may send this")
        }
    }
}

/** Params: data (optional, a link), action (optional, default "view"), package (optional), extras (optional). */
class StartActivityAction(private val context: Context) : ActionExecutor {
    override val type = "start_activity"

    override suspend fun execute(config: ActionConfig) {
        val params = config.params
        val intent = params.toIntent(params["action"]?.trim().orEmpty().ifEmpty { Intent.ACTION_VIEW })
        params["data"]?.trim()?.takeIf { it.isNotEmpty() }?.let { intent.data = Uri.parse(it) }
        // Android 10+ silently blocks activity starts from the background unless the app may draw overlays.
        check(Settings.canDrawOverlays(context)) { "Display over other apps permission is required" }
        try {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            error("No app can open this")
        } catch (e: SecurityException) {
            error("The other app does not allow this")
        }
    }
}

private fun Map<String, String>.toIntent(action: String) = Intent(action).also { intent ->
    this["package"]?.takeIf { it.isNotBlank() }?.let(intent::setPackage)
    requirePairs("extras", '=').forEach { (name, value) -> intent.putExtra(name, value) }
}
