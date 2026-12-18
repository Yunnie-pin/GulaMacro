package id.gulamacro.plugins.triggers

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import id.gulamacro.core.model.TriggerConfig
import id.gulamacro.core.plugin.TriggerProvider

/** Params: state ("connected"/"disconnected"). */
class WifiTrigger(context: Context) : TriggerProvider {
    override val type = "wifi"
    override val needsForegroundService = true

    private val connectivity = context.getSystemService(ConnectivityManager::class.java)
    private var callback: ConnectivityManager.NetworkCallback? = null

    @Synchronized
    override fun start(configs: Set<TriggerConfig>, onFire: (TriggerConfig, Map<String, String>) -> Unit) {
        // Registering replays the current connection; starting from the real state keeps that from firing.
        var connected = isWifiActive()
        val networks = mutableSetOf<Network>()
        val newCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                networks += network
                changeTo(true)
            }

            override fun onLost(network: Network) {
                networks -= network
                changeTo(networks.isNotEmpty())
            }

            private fun changeTo(nowConnected: Boolean) {
                if (nowConnected == connected) return
                connected = nowConnected
                val state = if (nowConnected) "connected" else "disconnected"
                configs.filter { it.params["state"] == state }.forEach { onFire(it, mapOf("state" to state)) }
            }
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

    private fun isWifiActive(): Boolean =
        connectivity.getNetworkCapabilities(connectivity.activeNetwork)
            ?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true
}
