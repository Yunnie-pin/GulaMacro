package id.gulamacro.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import androidx.core.app.NotificationCompat.MessagingStyle
import id.gulamacro.GulaApp

/** Passes notifications on to the "notification" trigger. Bound by the system once the user grants access. */
class NotificationWatcher : NotificationListenerService() {

    private val trigger get() = (application as GulaApp).graph.notificationTrigger

    override fun onNotificationPosted(sbn: StatusBarNotification) {
        val notification = sbn.notification
        // Our own would let a macro trigger itself; ongoing ones (music, downloads) change every second;
        // a group summary only repeats the notifications inside it.
        val ignored = sbn.packageName == packageName ||
            sbn.isOngoing ||
            notification.flags and Notification.FLAG_GROUP_SUMMARY != 0
        if (ignored) return
        trigger.onPosted(
            key = sbn.key,
            packageName = sbn.packageName,
            title = notification.extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty(),
            text = notification.extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty(),
            sentAt = notification.newestMessageTime(),
        )
    }

    private fun Notification.newestMessageTime(): Long =
        MessagingStyle.extractMessagingStyleFromNotification(this)?.messages?.maxOfOrNull { it.timestamp } ?: 0

    override fun onNotificationRemoved(sbn: StatusBarNotification) = trigger.onRemoved(sbn.key)
}
