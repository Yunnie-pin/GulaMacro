package id.gulamacro.plugins.triggers

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.IntentCompat
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import id.gulamacro.plugins.registerSystemReceiver

/** Params: device (its Bluetooth name), state ("connected"/"disconnected"). */
class BluetoothDeviceTrigger(private val context: Context) : TriggerProvider {
    override val type = "bluetooth_device"
    override val needsForegroundService = true

    private var receiver: BroadcastReceiver? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val state = if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED) "connected" else "disconnected"
                val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                val data = mapOf("state" to state, "device" to (device?.let(::nameOf) ?: return))
                configs.matching(data).forEach { onFire(it, data) }
            }
        }
        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED).apply {
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
        }
        context.registerSystemReceiver(newReceiver, filter)
        receiver = newReceiver
    }

    @Synchronized
    override fun stop() {
        receiver?.let(context::unregisterReceiver)
        receiver = null
    }

    // The system only delivers these broadcasts to apps that hold the Bluetooth permission.
    @SuppressLint("MissingPermission")
    private fun nameOf(device: BluetoothDevice): String? = device.name
}
