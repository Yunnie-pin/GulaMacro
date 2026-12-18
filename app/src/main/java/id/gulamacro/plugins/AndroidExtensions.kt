package id.gulamacro.plugins

import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build

// Android 13+ requires an export flag; system broadcasts still arrive when not exported.
fun Context.registerSystemReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
    } else {
        registerReceiver(receiver, filter)
    }
}

class BatteryReader(context: Context) {
    private val manager = context.getSystemService(BatteryManager::class.java)

    fun level(): Int = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

    fun isCharging(): Boolean = manager.isCharging
}
