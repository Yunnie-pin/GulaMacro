package id.gulamacro.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.gulamacro.GulaApp

/**
 * Receiving either broadcast starts the process, and GulaApp then rebuilds the app graph,
 * which re-registers triggers, re-arms alarms and restarts the foreground service if needed.
 */
class BootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            (context.applicationContext as GulaApp).graph.bootTrigger.onBoot()
        }
    }
}
