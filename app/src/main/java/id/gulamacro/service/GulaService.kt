package id.gulamacro.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import id.gulamacro.GulaApp
import id.gulamacro.MainActivity
import id.gulamacro.R

/**
 * Keeps the process alive while a trigger needs a runtime-registered listener or a macro is waiting for its time.
 * It holds no logic: listeners live in the trigger providers.
 */
class GulaService : Service() {

    private val switch get() = (application as GulaApp).graph.serviceSwitch

    override fun onBind(intent: Intent?) = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        instance = this
        switch.onForeground(startId)
        return START_STICKY
    }

    override fun onDestroy() {
        instance = null
        switch.onDestroyed()
    }

    private fun buildNotification(): Notification {
        val channel = NotificationChannel(
            CHANNEL_ID,
            getString(R.string.service_channel_name),
            NotificationManager.IMPORTANCE_MIN,
        )
        getSystemService(NotificationManager::class.java).createNotificationChannel(channel)

        val openApp = PendingIntent.getActivity(
            this,
            0,
            Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_gula_logo)
            .setContentTitle(getString(R.string.service_notification_title))
            .setContentIntent(openApp)
            .setOngoing(true)
            .build()
    }

    companion object {
        private const val CHANNEL_ID = "automation"
        private const val NOTIFICATION_ID = 1

        @Volatile
        private var instance: GulaService? = null

        fun newSwitch(context: Context) = ServiceSwitch(
            start = { start(context) },
            // Unlike stopService, this leaves the service alone when another start is on its way.
            stop = { startId -> instance?.stopSelf(startId) },
        )

        private fun start(context: Context) {
            try {
                context.startForegroundService(Intent(context, GulaService::class.java))
            } catch (e: IllegalStateException) {
                // Android 12+ refuses background starts outside exemptions (boot, app in foreground).
                // Opening the app (Automation.onResume) or a reboot brings the service back.
            }
        }
    }
}
