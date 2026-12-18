package id.gulamacro.ui.catalog

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import id.gulamacro.R
import id.gulamacro.plugins.currentSsid
import id.gulamacro.plugins.frugalProvider
import java.util.Locale
import kotlin.coroutines.resume
import kotlinx.coroutines.suspendCancellableCoroutine

val LOCATION_PERMISSIONS = listOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)

val BLUETOOTH_PERMISSIONS =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) listOf(Manifest.permission.BLUETOOTH_CONNECT) else emptyList()

/** Something the phone can fill in for the user, so nobody has to type a network name or coordinates. */
enum class DeviceValue(@StringRes val label: Int, val permissions: List<String>) {
    PAIRED_DEVICES(R.string.show_paired_devices, BLUETOOTH_PERMISSIONS),
    CURRENT_WIFI(R.string.use_current_wifi, LOCATION_PERMISSIONS),
    CURRENT_PLACE(R.string.use_current_place, LOCATION_PERMISSIONS),
}

/** Values to choose from; empty when Bluetooth, Wi-Fi or location is off. Call only with the permissions granted. */
suspend fun DeviceValue.load(context: Context): List<String> = when (this) {
    DeviceValue.PAIRED_DEVICES -> pairedDevices(context)
    DeviceValue.CURRENT_WIFI -> listOfNotNull(currentSsid(context))
    DeviceValue.CURRENT_PLACE -> listOfNotNull(currentLocation(context)).map {
        "%.5f,%.5f".format(Locale.ROOT, it.latitude, it.longitude)
    }
}

@SuppressLint("MissingPermission")
private fun pairedDevices(context: Context): List<String> =
    context.getSystemService(BluetoothManager::class.java)?.adapter?.bondedDevices.orEmpty()
        .mapNotNull { it.name }
        .distinct()
        .sorted()

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? {
    val manager = context.getSystemService(LocationManager::class.java)
    val provider = manager.frugalProvider() ?: return null
    return suspendCancellableCoroutine { continuation ->
        val signal = CancellationSignal()
        continuation.invokeOnCancellation { signal.cancel() }
        LocationManagerCompat.getCurrentLocation(manager, provider, signal, ContextCompat.getMainExecutor(context)) {
            continuation.resume(it)
        }
    }
}
