package id.gulamacro.plugins.triggers

import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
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
        val names = DeviceNames(pairedNames())
        val newReceiver = object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val state = if (intent.action == BluetoothDevice.ACTION_ACL_CONNECTED) "connected" else "disconnected"
                val device = IntentCompat.getParcelableExtra(intent, BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
                    ?: return
                val name = names.resolve(device.address, nameOf(device)) ?: return
                val data = mapOf("state" to state, "device" to name)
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

    private fun pairedNames(): Map<String, String> = try {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty()
            .mapNotNull { device -> nameOf(device)?.let { device.address to it } }
            .toMap()
    } catch (e: SecurityException) {
        // Not granted yet: names are then learned as devices connect.
        emptyMap()
    }
}

/** Remembers names by address, because Android hides them once Bluetooth itself is being turned off. */
class DeviceNames(known: Map<String, String>) {
    private val names = known.toMutableMap()

    fun resolve(address: String, current: String?): String? {
        if (current != null) names[address] = current
        return names[address]
    }
}
