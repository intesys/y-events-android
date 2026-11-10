package it.intesys.yevents.connectivity

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Build
import java.lang.Exception

open class ConnectivityMonitor(
    var onConnectionAvailable: () -> Unit,
    var onConnectionLost: () -> Unit = {}) {

    @Suppress("DEPRECATION")
    private val intentFilter = IntentFilter(ConnectivityManager.CONNECTIVITY_ACTION)

    private val broadCastReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            context?.let {
                checkConnection(context)
            }
        }
    }

    private var networkCallback: ConnectivityManager.NetworkCallback = object : ConnectivityManager.NetworkCallback() {

        override fun onAvailable(network: Network) {
            super.onAvailable(network)
            onConnectionAvailable.invoke()
        }

        override fun onLost(network: Network) {
            super.onLost(network)
            onConnectionLost.invoke()
        }
    }

    private fun getConnectivityManager(context: Context): ConnectivityManager {
        return context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }

    open fun isConnected(context: Context): Boolean {
        val connectivityManager = getConnectivityManager(context)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            connectivityManager.run {
                getNetworkCapabilities(connectivityManager.activeNetwork)?.let {
                    it.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)
                            || it.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                }
            } ?: false
        } else {
            connectivityManager.activeNetworkInfo?.run {
                type == ConnectivityManager.TYPE_MOBILE
                        || type == ConnectivityManager.TYPE_WIFI
            } ?: false
        }
    }

    fun checkConnection(context: Context) {
        if (isConnected(context)) {
            onConnectionAvailable.invoke()
        } else {
            onConnectionLost.invoke()
        }
    }

    open fun start(context: Context) {
        checkConnection(context)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            context.applicationContext.registerReceiver(broadCastReceiver, intentFilter)
        } else {
            getConnectivityManager(context).registerDefaultNetworkCallback(networkCallback)
        }
    }

    @Throws(Exception::class)
    open fun stop(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            context.applicationContext.unregisterReceiver(broadCastReceiver)
        } else {
            try {
                getConnectivityManager(context).unregisterNetworkCallback(networkCallback)
            } catch (exception: Exception){
                throw exception
            }
        }
    }

}