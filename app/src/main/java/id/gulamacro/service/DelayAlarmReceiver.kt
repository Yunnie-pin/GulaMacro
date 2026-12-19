package id.gulamacro.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import id.gulamacro.GulaApp
import id.gulamacro.plugins.wakeUpAt

/** Wakes the phone at the end of a long "delay" action. */
class DelayAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        (context.applicationContext as GulaApp).graph.delayAction.onAlarm(intent.getIntExtra(EXTRA_ID, 0))
    }

    companion object {
        private const val EXTRA_ID = "id"

        fun schedule(context: Context, id: Int, millis: Long) {
            val intent = Intent(context, DelayAlarmReceiver::class.java).putExtra(EXTRA_ID, id)
            context.getSystemService(AlarmManager::class.java).wakeUpAt(
                AlarmManager.ELAPSED_REALTIME_WAKEUP,
                SystemClock.elapsedRealtime() + millis,
                PendingIntent.getBroadcast(
                    context,
                    id,
                    intent,
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }
    }
}
