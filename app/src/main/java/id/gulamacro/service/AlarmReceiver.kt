package id.gulamacro.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.Uri
import id.gulamacro.GulaApp
import id.gulamacro.core.model.TriggerConfig
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** Receives time-trigger alarms, even when the process had to be started for them. */
class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val json = intent.getStringExtra(EXTRA_CONFIG) ?: return
        val config = Json.decodeFromString<TriggerConfig>(json)
        (context.applicationContext as GulaApp).graph.timeTrigger.onAlarm(config)
    }

    companion object {
        private const val EXTRA_CONFIG = "config"

        // The data URI makes each config's PendingIntent distinct, since extras are ignored when matching.
        fun intent(context: Context, config: TriggerConfig): Intent {
            val json = Json.encodeToString(config)
            return Intent(context, AlarmReceiver::class.java)
                .setData(Uri.parse("gulamacro://alarm/${json.hashCode()}"))
                .putExtra(EXTRA_CONFIG, json)
        }
    }
}
