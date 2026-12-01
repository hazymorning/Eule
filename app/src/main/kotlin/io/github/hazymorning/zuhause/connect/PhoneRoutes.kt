package io.github.hazymorning.zuhause.connect

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.os.Build
import io.github.hazymorning.zuhause.haclient.Route
import io.github.hazymorning.zuhause.haclient.RouteKind
import io.github.hazymorning.zuhause.haclient.Routes
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate

/**
 * The phone's routes while collected (sign-in decision S11): the local route is a Wi-Fi or Ethernet network, with or
 * without internet; the internet route is the default network.
 */
fun Context.routes(): Flow<Routes> =
    callbackFlow {
        val connectivity = getSystemService(ConnectivityManager::class.java)
        // Both callbacks run on the one connectivity thread, so these need no lock.
        val locals = LinkedHashMap<Network, Route>()
        var internet: Route? = null
        val publish = { trySend(Routes(local = locals.values.lastOrNull(), internet = internet)) }
        val local =
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    if (network !in locals) {
                        locals[network] = network.toRoute(RouteKind.Local)
                        publish()
                    }
                }

                override fun onLost(network: Network) {
                    locals.remove(network)
                    publish()
                }
            }
        val default =
            object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                    val kind = capabilities.routeKind
                    if (internet?.id != network.networkHandle || internet?.kind != kind) {
                        internet = network.toRoute(kind)
                        publish()
                    }
                }

                override fun onLost(network: Network) {
                    if (internet?.id == network.networkHandle) internet = null
                    publish()
                }
            }
        val wifiOrEthernet =
            NetworkRequest
                .Builder()
                .addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
                .addTransportType(NetworkCapabilities.TRANSPORT_ETHERNET)
                .removeCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
        publish()
        connectivity.registerNetworkCallback(wifiOrEthernet, local)
        connectivity.registerDefaultNetworkCallback(default)
        awaitClose {
            connectivity.unregisterNetworkCallback(local)
            connectivity.unregisterNetworkCallback(default)
        }
    }.conflate()

/** Whether the app may reach addresses on the local network: always below Android 17, else with the permission. */
fun Context.isLocalNetworkAllowed(): Boolean =
    Build.VERSION.SDK_INT < Build.VERSION_CODES.CINNAMON_BUN ||
        checkSelfPermission(Manifest.permission.ACCESS_LOCAL_NETWORK) == PackageManager.PERMISSION_GRANTED

private val NetworkCapabilities.routeKind: RouteKind
    get() =
        when {
            hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> RouteKind.Vpn
            isLocal -> RouteKind.Local
            else -> RouteKind.Cellular
        }

private val NetworkCapabilities.isLocal: Boolean
    get() = hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)

private fun Network.toRoute(kind: RouteKind): Route =
    Route(id = networkHandle, kind = kind, socketFactory = socketFactory) { host -> getAllByName(host).toList() }
