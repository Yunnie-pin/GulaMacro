package id.gulamacro.ui.catalog

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build

val deviceOemBrand: OemBrand? = OemBrand.of(Build.MANUFACTURER)

/** Opens the first vendor screen that exists on this device, or the app details page. */
fun OemBrand.openSettings(context: Context) {
    val vendorScreen = screens
        .map { (pkg, cls) -> Intent().setComponent(ComponentName(pkg, cls)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        .firstOrNull { it.resolveActivity(context.packageManager) != null }
    val intent = vendorScreen ?: appDetails(Uri.parse("package:${context.packageName}"))
    try {
        context.startActivity(intent)
    } catch (e: SecurityException) {
        // Some vendor screens are not exported to third-party apps even though they resolve.
        context.startActivity(appDetails(Uri.parse("package:${context.packageName}")))
    }
}
