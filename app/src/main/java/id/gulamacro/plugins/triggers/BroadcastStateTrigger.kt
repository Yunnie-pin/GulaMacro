package id.gulamacro.plugins.triggers

import android.bluetooth.BluetoothAdapter
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import id.gulamacro.plugins.registerSystemReceiver

/**
 * Fires configs whose "state" param equals the state read from a system broadcast.
 * These broadcasts only reach runtime receivers, so a foreground service keeps them alive.
 */
class BroadcastStateTrigger(
    private val context: Context,
    override val type: String,
    private val actions: List<String>,
    private val stateOf: (Intent) -> String?,
) : TriggerProvider {
    override val needsForegroundService = true

    private var receiver: BroadcastReceiver? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val state = stateOf(intent) ?: return
                configs.filter { it.params["state"] == state }.forEach { onFire(it, mapOf("state" to state)) }
            }
        }
        context.registerSystemReceiver(newReceiver, IntentFilter().apply { actions.forEach(::addAction) })
        receiver = newReceiver
    }

    @Synchronized
    override fun stop() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }
}

/** Params: state ("connected"/"disconnected"). */
fun chargingTrigger(context: Context) = BroadcastStateTrigger(
    context,
    type = "charging",
    actions = listOf(Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED),
) { intent ->
    when (intent.action) {
        Intent.ACTION_POWER_CONNECTED -> "connected"
        Intent.ACTION_POWER_DISCONNECTED -> "disconnected"
        else -> null
    }
}

/** Params: state ("on"/"off"). */
fun screenTrigger(context: Context) = BroadcastStateTrigger(
    context,
    type = "screen",
    actions = listOf(Intent.ACTION_SCREEN_ON, Intent.ACTION_SCREEN_OFF),
) { intent ->
    when (intent.action) {
        Intent.ACTION_SCREEN_ON -> "on"
        Intent.ACTION_SCREEN_OFF -> "off"
        else -> null
    }
}

/** Params: state ("on"/"off"). */
fun bluetoothTrigger(context: Context) = BroadcastStateTrigger(
    context,
    type = "bluetooth",
    actions = listOf(BluetoothAdapter.ACTION_STATE_CHANGED),
) { intent ->
    when (intent.getIntExtra(BluetoothAdapter.EXTRA_STATE, BluetoothAdapter.ERROR)) {
        BluetoothAdapter.STATE_ON -> "on"
        BluetoothAdapter.STATE_OFF -> "off"
        else -> null
    }
}
