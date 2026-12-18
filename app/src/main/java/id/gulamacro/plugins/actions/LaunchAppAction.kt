package id.gulamacro.plugins.actions

import android.content.Context
import android.content.Intent
import android.provider.Settings
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireString

/** Params: package. */
class LaunchAppAction(private val context: Context) : ActionExecutor {
    override val type = "launch_app"

    override suspend fun execute(config: ActionConfig) {
        val packageName = config.params.requireString("package")
        val intent = checkNotNull(context.packageManager.getLaunchIntentForPackage(packageName)) {
            "App $packageName is not installed"
        }
        // Android 10+ silently blocks activity starts from the background unless the app may draw overlays.
        check(Settings.canDrawOverlays(context)) { "Display over other apps permission is required" }
        context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
