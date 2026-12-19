package id.gulamacro.plugins

import android.app.AppOpsManager
import android.content.Context
import android.os.Process
import android.provider.Settings

/** Fails with a reason instead of letting the phone silently ignore an activity start from the background. */
fun Context.requireBackgroundStart() {
    check(Settings.canDrawOverlays(this)) { "Display over other apps permission is required" }
    check(allowsBackgroundWindows()) { "Permission for pop-up windows from the background is required" }
}

/**
 * Xiaomi's own permission for opening windows from the background. It has no public API, only a number,
 * so a phone that does not know it counts as allowed.
 */
fun Context.allowsBackgroundWindows(): Boolean = try {
    val mode = AppOpsManager::class.java
        .getMethod("checkOpNoThrow", Int::class.java, Int::class.java, String::class.java)
        .invoke(getSystemService(AppOpsManager::class.java), XIAOMI_BACKGROUND_WINDOWS, Process.myUid(), packageName)
    mode == AppOpsManager.MODE_ALLOWED
} catch (e: ReflectiveOperationException) {
    true
}

private const val XIAOMI_BACKGROUND_WINDOWS = 10021
