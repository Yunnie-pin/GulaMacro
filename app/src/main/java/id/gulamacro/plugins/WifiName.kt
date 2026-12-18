package id.gulamacro.plugins

import android.content.Context
import android.net.wifi.WifiManager

/** The connected network's name, or null when there is none or Android hides it (no location access). */
@Suppress("DEPRECATION") // The replacement only works inside a network callback, and only on Android 12+.
fun currentSsid(context: Context): String? =
    cleanSsid(context.applicationContext.getSystemService(WifiManager::class.java).connectionInfo?.ssid)

/** Android wraps readable names in quotes and reports hidden ones as "<unknown ssid>". */
fun cleanSsid(raw: String?): String? =
    raw?.takeIf { it.length > 2 && it.startsWith('"') && it.endsWith('"') }?.drop(1)?.dropLast(1)
