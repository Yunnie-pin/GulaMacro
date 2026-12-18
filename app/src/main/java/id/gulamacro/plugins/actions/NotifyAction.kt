package id.gulamacro.plugins.actions

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import id.gulamacro.R
import id.gulamacro.core.model.ActionConfig
import id.gulamacro.core.plugin.ActionExecutor
import id.gulamacro.core.plugin.requireString
import java.util.concurrent.atomic.AtomicInteger

/** Params: title, text (optional). */
class NotifyAction(private val context: Context) : ActionExecutor {
    override val type = "notify"

    private val manager = context.getSystemService(NotificationManager::class.java)
    private val nextId = AtomicInteger(FIRST_ID)

    override suspend fun execute(config: ActionConfig) {
        val title = config.params.requireString("title")
        check(canNotify()) { "Notifications are not allowed" }
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, context.getString(R.string.macro_channel_name), NotificationManager.IMPORTANCE_DEFAULT),
        )
        val notification = Notification.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_gula_logo)
            .setContentTitle(title)
            .setContentText(config.params["text"])
            .setAutoCancel(true)
            .build()
        manager.notify(nextId.getAndIncrement(), notification)
    }

    private fun canNotify(): Boolean {
        val permitted = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
        return permitted && manager.areNotificationsEnabled()
    }

    private companion object {
        const val CHANNEL_ID = "macro_notifications"

        // Below this the IDs are reserved for the app's own notifications (e.g. the foreground service).
        const val FIRST_ID = 1000
    }
}
