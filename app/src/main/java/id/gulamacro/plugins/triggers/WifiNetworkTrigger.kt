package id.gulamacro.plugins.triggers

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.wifi.WifiInfo
import android.os.Build
import androidx.annotation.RequiresApi
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider
import id.gulamacro.plugins.cleanSsid
import id.gulamacro.plugins.currentSsid

/** Params: ssid, state ("connected"/"disconnected"). Android only reveals network names with location access. */
class WifiNetworkTrigger(private val context: Context) : TriggerProvider {
    override val type = "wifi_network"
    override val needsForegroundService = true

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var callback: ConnectivityManager.NetworkCallback? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        val connections = NamedConnections(existing = currentWifiNetworks())
        val onChange = { state: String, ssid: String ->
            val data = mapOf("state" to state, "ssid" to ssid)
            configs.matching(data).forEach { onFire(it, data) }
        }
        val newCallback = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Callback(ConnectivityManager.NetworkCallback.FLAG_INCLUDE_LOCATION_INFO, connections, onChange)
        } else {
            Callback(connections, onChange)
        }
        val request = NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build()
        connectivity.registerNetworkCallback(request, newCallback)
        callback = newCallback
    }

    @Synchronized
    override fun stop() {
        callback?.let(connectivity::unregisterNetworkCallback)
        callback = null
    }

    // activeNetwork would be the VPN, not the Wi-Fi below it, when one is on.
    @Suppress("DEPRECATION")
    private fun currentWifiNetworks(): Set<Network> = connectivity.allNetworks.filter {
        connectivity.getNetworkCapabilities(it)?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
    }.toSet()

    private inner class Callback : ConnectivityManager.NetworkCallback {
        private val connections: NamedConnections<Network>
        private val onChange: (state: String, ssid: String) -> Unit

        constructor(connections: NamedConnections<Network>, onChange: (String, String) -> Unit) : super() {
            this.connections = connections
            this.onChange = onChange
        }

        @RequiresApi(Build.VERSION_CODES.S)
        constructor(
            flags: Int,
            connections: NamedConnections<Network>,
            onChange: (String, String) -> Unit,
        ) : super(flags) {
            this.connections = connections
            this.onChange = onChange
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val ssid = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                cleanSsid((capabilities.transportInfo as? WifiInfo)?.ssid)
            } else {
                currentSsid(context)
            }
            if (ssid != null && connections.seen(network, ssid)) onChange("connected", ssid)
        }

        override fun onLost(network: Network) {
            connections.lost(network)?.let { onChange("disconnected", it) }
        }
    }
}

/** Remembers the name behind each connection, because a lost one no longer reveals it. */
class NamedConnections<T>(private val existing: Set<T>) {
    private val names = mutableMapOf<T, String>()

    /** True the first time a connection shows up, except for those that were already there at the start. */
    fun seen(connection: T, name: String): Boolean = names.put(connection, name) == null && connection !in existing

    fun lost(connection: T): String? = names.remove(connection)
}
