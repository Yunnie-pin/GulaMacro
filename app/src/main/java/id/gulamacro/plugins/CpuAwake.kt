package id.gulamacro.plugins

import android.content.Context
import android.os.PowerManager
import id.gulamacro.core.engine.StayAwake

// Counted from the last hold; an action that never ends must not drain the battery.
private const val MAX_AWAKE_MILLIS = 10 * 60 * 1000L

fun cpuAwake(context: Context): StayAwake {
    val lock = context.getSystemService(PowerManager::class.java)
        .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "gulamacro:run")
        .apply { setReferenceCounted(false) }
    return StayAwake(turnOn = { lock.acquire(MAX_AWAKE_MILLIS) }, turnOff = lock::release)
}
