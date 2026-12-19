package id.gulamacro.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import id.gulamacro.GulaApp
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.plugins.wakeUpAt
import java.time.LocalDateTime
import java.time.ZoneId
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Receives time-trigger alarms, even when the process had to be started for them. */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val config = Json.decodeFromString<TriggerConfig>(intent.getStringExtra(EXTRA_CONFIG) ?: return)
        val due = LocalDateTime.parse(intent.getStringExtra(EXTRA_DUE) ?: return)
        (context.applicationContext as GulaApp).graph.timeTriggers.find { it.type == config.type }?.onAlarm(config, due)
    }

    companion object {
        private const val EXTRA_CONFIG = "config"
        private const val EXTRA_DUE = "due"

        fun schedule(context: Context, config: TriggerConfig, due: LocalDateTime, wakeAt: LocalDateTime) {
            val intent = intent(context, config).putExtra(EXTRA_DUE, due.toString())
            context.getSystemService(AlarmManager::class.java).wakeUpAt(
                AlarmManager.RTC_WAKEUP,
                wakeAt.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli(),
                pendingIntent(context, intent),
            )
        }

        fun cancel(context: Context, config: TriggerConfig) =
            context.getSystemService(AlarmManager::class.java).cancel(pendingIntent(context, intent(context, config)))

        private fun pendingIntent(context: Context, intent: Intent): PendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

        // The data URI makes each config's PendingIntent distinct, since extras are ignored when matching.
        private fun intent(context: Context, config: TriggerConfig): Intent {
            val json = Json.encodeToString(config)
            return Intent(context, AlarmReceiver::class.java)
                .setData(Uri.parse("gulamacro://alarm/${json.hashCode()}"))
                .putExtra(EXTRA_CONFIG, json)
        }
    }
}
