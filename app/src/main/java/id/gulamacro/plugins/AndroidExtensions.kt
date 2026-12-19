package id.gulamacro.plugins

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build

/**
 * For broadcasts only the system may send, so exporting is safe. It is also needed on Android 13+: Bluetooth runs
 * under its own user ID, and its broadcasts do not reach receivers that are not exported.
 */
fun Context.registerSystemReceiver(receiver: BroadcastReceiver, filter: IntentFilter) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        registerReceiver(receiver, filter, Context.RECEIVER_EXPORTED)
    } else {
        registerReceiver(receiver, filter)
    }
}

/** Fires on time even while the phone sleeps. */
fun AlarmManager.wakeUpAt(type: Int, millis: Long, pendingIntent: PendingIntent) {
    // Without the exact-alarm permission (Android 12+), fall back to an inexact alarm instead of failing.
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !canScheduleExactAlarms()) {
        setAndAllowWhileIdle(type, millis, pendingIntent)
    } else {
        setExactAndAllowWhileIdle(type, millis, pendingIntent)
    }
}

class BatteryReader(context: Context) {
    private val manager = context.getSystemService(BatteryManager::class.java)

    fun level(): Int = manager.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)

    fun isCharging(): Boolean = manager.isCharging
}
