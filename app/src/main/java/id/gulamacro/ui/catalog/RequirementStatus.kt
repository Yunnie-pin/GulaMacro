package id.gulamacro.ui.catalog

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.core.app.NotificationManagerCompat
import id.gulamacro.plugins.allowsBackgroundWindows
import id.gulamacro.plugins.hasBackgroundLocation
import id.gulamacro.plugins.hasPermission

fun Requirement.isGranted(context: Context): Boolean {
    val notifications = context.getSystemService(NotificationManager::class.java)
    return when (this) {
        Requirement.NOTIFICATIONS -> notifications.areNotificationsEnabled() &&
            (
                Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                    context.hasPermission(Manifest.permission.POST_NOTIFICATIONS)
                )
        Requirement.EXACT_ALARM -> Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
        Requirement.DO_NOT_DISTURB -> notifications.isNotificationPolicyAccessGranted
        Requirement.OVERLAY -> Settings.canDrawOverlays(context)
        Requirement.BACKGROUND_WINDOWS -> context.allowsBackgroundWindows()
        Requirement.WRITE_SETTINGS -> Settings.System.canWrite(context)
        Requirement.NOTIFICATION_ACCESS -> context.packageName in NotificationManagerCompat.getEnabledListenerPackages(context)
        Requirement.ACCESSIBILITY -> context.getSystemService(AccessibilityManager::class.java)
            .getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            .any { it.resolveInfo.serviceInfo.packageName == context.packageName }
        Requirement.LOCATION -> context.hasBackgroundLocation()
        Requirement.BLUETOOTH -> BLUETOOTH_PERMISSIONS.all(context::hasPermission)
        Requirement.BATTERY_OPTIMIZATION ->
            context.getSystemService(PowerManager::class.java).isIgnoringBatteryOptimizations(context.packageName)
    }
}

/** Permissions to ask for with the system dialog next; empty when only a settings screen can grant this. */
fun Requirement.nextPermissions(context: Context): List<String> = when (this) {
    // Android only accepts the background request after, and apart from, the first one.
    Requirement.LOCATION ->
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && LOCATION_PERMISSIONS.all(context::hasPermission)) {
            listOf(Manifest.permission.ACCESS_BACKGROUND_LOCATION)
        } else {
            LOCATION_PERMISSIONS
        }
    Requirement.BLUETOOTH -> BLUETOOTH_PERMISSIONS
    else -> emptyList()
}

/** The system settings screen where the user grants this requirement. */
fun Requirement.settingsIntent(context: Context): Intent {
    val packageUri = Uri.parse("package:${context.packageName}")
    return when (this) {
        Requirement.NOTIFICATIONS -> Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        Requirement.EXACT_ALARM -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri)
        } else {
            appDetails(packageUri)
        }
        Requirement.DO_NOT_DISTURB -> Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
        Requirement.OVERLAY -> Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, packageUri)
        Requirement.BACKGROUND_WINDOWS -> Intent("miui.intent.action.APP_PERM_EDITOR")
            .putExtra("extra_pkgname", context.packageName)
        Requirement.WRITE_SETTINGS -> Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, packageUri)
        Requirement.NOTIFICATION_ACCESS -> Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        Requirement.ACCESSIBILITY -> Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        Requirement.LOCATION, Requirement.BLUETOOTH -> appDetails(packageUri)
        Requirement.BATTERY_OPTIMIZATION -> Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
    }
}

fun appDetails(packageUri: Uri) = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri)
