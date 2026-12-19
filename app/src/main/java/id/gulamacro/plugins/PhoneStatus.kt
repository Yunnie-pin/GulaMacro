package id.gulamacro.plugins

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import android.os.storage.StorageManager
import id.gulamacro.R

/** How the phone is doing. The use of the processor is missing: Android hides that from apps. */
data class PhoneStatus(
    val ramUsed: Long,
    val ramTotal: Long,
    val storageFree: Long,
    val storageTotal: Long,
    val batteryPercent: Int,
    val batteryCelsius: Int,
    /** From 0 (normal) to 6 (about to shut down), or null before Android 10. */
    val heat: Int?,
) {
    val ramPercent: Int get() = (ramUsed * 100 / ramTotal).toInt()
    val storageFreeGb: Long get() = storageFree / STORAGE_GB
}

/** Like the phone's own settings and shops: memory counts in powers of two, storage in powers of ten. */
private const val RAM_GB = 1L shl 30
private const val STORAGE_GB = 1_000_000_000L

fun readPhoneStatus(context: Context): PhoneStatus {
    val memory = ActivityManager.MemoryInfo().also { context.getSystemService(ActivityManager::class.java).getMemoryInfo(it) }
    val storage = context.getSystemService(StorageStatsManager::class.java)
    // Android keeps the last battery report; asking for it registers nothing.
    val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    return PhoneStatus(
        ramUsed = memory.totalMem - memory.availMem,
        ramTotal = memory.totalMem,
        storageFree = storage.getFreeBytes(StorageManager.UUID_DEFAULT),
        storageTotal = storage.getTotalBytes(StorageManager.UUID_DEFAULT),
        batteryPercent = BatteryReader(context).level(),
        batteryCelsius = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10,
        heat = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            context.getSystemService(PowerManager::class.java).currentThermalStatus
        } else {
            null
        },
    )
}

/** The status as a few lines, ready for a message. */
fun describeStatus(context: Context, status: PhoneStatus): String = listOfNotNull(
    context.getString(R.string.status_ram, status.ramPercent, status.ramUsed.toFloat() / RAM_GB, status.ramTotal.toFloat() / RAM_GB),
    context.getString(R.string.status_storage, status.storageFreeGb, status.storageTotal / STORAGE_GB),
    context.getString(R.string.status_battery, status.batteryPercent, status.batteryCelsius),
    status.heat?.let { context.getString(R.string.status_heat, context.getString(heatName(it))) },
).joinToString("\n")

private fun heatName(heat: Int) = when {
    heat < PowerManager.THERMAL_STATUS_MODERATE -> R.string.heat_normal
    heat == PowerManager.THERMAL_STATUS_MODERATE -> R.string.heat_warm
    else -> R.string.heat_hot
}
