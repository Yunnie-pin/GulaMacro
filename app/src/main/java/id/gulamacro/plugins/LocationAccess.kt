package id.gulamacro.plugins

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build

fun Context.hasPermission(permission: String): Boolean =
    checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

/** Macros run in the background, where Android 10+ asks for a second permission. */
fun Context.hasBackgroundLocation(): Boolean = hasPermission(Manifest.permission.ACCESS_FINE_LOCATION) &&
    (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q || hasPermission(Manifest.permission.ACCESS_BACKGROUND_LOCATION))

/** The most frugal location source this phone has; GPS only when nothing else exists. */
fun LocationManager.frugalProvider(): String? =
    listOf("fused", LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER).firstOrNull { it in allProviders }
