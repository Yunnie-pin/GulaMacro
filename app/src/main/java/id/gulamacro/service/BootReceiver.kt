package id.gulamacro.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Intentionally empty: receiving the broadcast starts the process, and GulaApp then rebuilds
 * the app graph, which re-registers triggers and restarts the foreground service if needed.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) = Unit
}
