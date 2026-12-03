package com.soulbrowser.app

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged

data class NetworkStatus(val isOnline: Boolean, val isMetered: Boolean)

object NetworkConnectivityMonitor {
    fun observe(context: Context): Flow<NetworkStatus> = callbackFlow {
        val cm = runCatching {
            context.applicationContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        }.getOrNull()

        fun snap(): NetworkStatus = runCatching {
            if (cm == null) return@runCatching NetworkStatus(isOnline = true, isMetered = false)
            val c = cm.activeNetwork?.let(cm::getNetworkCapabilities)
            val online = c?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                c.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            NetworkStatus(isOnline = online, isMetered = cm.isActiveNetworkMetered)
        }.getOrElse { NetworkStatus(isOnline = true, isMetered = false) }

        trySend(snap())

        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(snap())
            }

            override fun onLost(network: Network) {
                trySend(snap())
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                trySend(snap())
            }
        }

        val registered = runCatching {
            cm?.registerDefaultNetworkCallback(cb)
            true
        }.getOrDefault(false)

        awaitClose {
            if (registered && cm != null) {
                runCatching { cm.unregisterNetworkCallback(cb) }
            }
        }
    }
        .catch { emit(NetworkStatus(isOnline = true, isMetered = false)) }
        .distinctUntilChanged()
}
