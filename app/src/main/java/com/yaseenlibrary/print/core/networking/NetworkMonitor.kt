package com.yaseenlibrary.print.core.networking

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.distinctUntilChanged

data class NetworkStatusInfo(
    val isConnected: Boolean,
    val isWifi: Boolean,
    val isEthernet: Boolean,
    val transportLabel: String
)

class NetworkMonitor(private val context: Context) {
    private val connectivityManager =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager

    fun currentNetworkInfo(): NetworkStatusInfo {
        val activeNetwork = connectivityManager.activeNetwork
            ?: return NetworkStatusInfo(false, false, false, "Disconnected")
        val caps = connectivityManager.getNetworkCapabilities(activeNetwork)
            ?: return NetworkStatusInfo(false, false, false, "Disconnected")
        val isWifi = caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
        val isEth = caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
        val isCell = caps.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
        val label = when {
            isWifi -> "Wi-Fi"
            isEth -> "Ethernet / LAN"
            isCell -> "Cellular (Local LAN unavailable)"
            else -> "Connected"
        }
        return NetworkStatusInfo(
            isConnected = isWifi || isEth || isCell,
            isWifi = isWifi,
            isEthernet = isEth,
            transportLabel = label
        )
    }

    fun observeNetwork(): Flow<NetworkStatusInfo> = callbackFlow {
        trySend(currentNetworkInfo())
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentNetworkInfo())
            }
            override fun onLost(network: Network) {
                trySend(currentNetworkInfo())
            }
            override fun onCapabilitiesChanged(network: Network, networkCapabilities: NetworkCapabilities) {
                trySend(currentNetworkInfo())
            }
        }
        val request = NetworkRequest.Builder().build()
        connectivityManager.registerNetworkCallback(request, callback)
        awaitClose {
            try {
                connectivityManager.unregisterNetworkCallback(callback)
            } catch (_: Exception) {}
        }
    }.distinctUntilChanged()
}
