package id.gulamacro.plugins.triggers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import id.gulamacro.plugins.PercentThreshold
import id.gulamacro.plugins.ThresholdCrossing
import id.gulamacro.plugins.registerSystemReceiver

/** Params: op ("below"/"above"), percent (0-100). Fires once when the level crosses the threshold. */
class BatteryLevelTrigger(private val context: Context) : TriggerProvider {
    override val type = "battery_level"
    override val needsForegroundService = true

    private var receiver: BroadcastReceiver? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        val crossings = configs.mapNotNull { config ->
            try {
                config to ThresholdCrossing(PercentThreshold.from(config.params))
            } catch (e: IllegalArgumentException) {
                null
            }
        }
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                if (level < 0 || scale <= 0) return
                val percent = level * 100 / scale
                crossings.filter { (_, crossing) -> crossing.update(percent) }
                    .forEach { (config, _) -> onFire(config, mapOf("percent" to percent.toString())) }
            }
        }
        // The battery broadcast is sticky: the current level arrives right away and becomes the baseline.
        context.registerSystemReceiver(newReceiver, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        receiver = newReceiver
    }

    @Synchronized
    override fun stop() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }
}
