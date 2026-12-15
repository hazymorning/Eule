package io.github.hazymorning.malu.ha

import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.NetworkCapabilities
import android.net.RouteInfo
import android.os.Build
import okhttp3.HttpUrl
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.security.MessageDigest

/**
 * Plain http carries the login in the clear, and on any other network the same private address or local name may
 * belong to someone else's device. So http is used only on the server's home networks, and only the user names those:
 * by signing in over http on one, or by saying so in the connection settings. Nothing the network answers can.
 */
object AddressPolicy {
    fun candidates(all: List<HttpUrl>, home: Boolean, last: HttpUrl?): List<HttpUrl> {
        val secure = all.filter { it.isHttps }
        val plain = all.filter { !it.isHttps }
        fun lastFirst(group: List<HttpUrl>) = if (last != null && last in group) listOf(last) + (group - last) else group
        return if (home) lastFirst(plain) + lastFirst(secure) else lastFirst(secure)
    }

    /**
     * Where the refresh token may go, https first. The connection's own http address follows at home, as it already
     * gets the access token; once it refused that, only while there is no https address to ask instead.
     */
    fun refreshBases(connected: HttpUrl, all: List<HttpUrl>, home: Boolean, refused: HttpUrl? = null): List<HttpUrl> {
        val secure = listOf(connected).filter { it.isHttps } + all.filter { it.isHttps && it != connected }
        val plain = !connected.isHttps && home && connected in all && (connected != refused || secure.isEmpty())
        return if (plain) secure + connected else secure
    }

    fun isUpgrade(from: HttpUrl, to: HttpUrl): Boolean = !from.isHttps && to.isHttps && from.host == to.host &&
        (to.port == from.port || from.port == HTTP_PORT && to.port == HTTPS_PORT)

    private const val HTTP_PORT = 80
    private const val HTTPS_PORT = 443

    fun sameServer(addresses: List<HttpUrl>, base: HttpUrl): Boolean =
        addresses.any { it == base || isUpgrade(it, base) }

    /** The address to go by while there is no connection: the [last] one, but an http one only at [home]. */
    fun fallback(last: HttpUrl?, all: List<HttpUrl>, home: Boolean): HttpUrl? =
        if (last != null && (last.isHttps || home)) last else all.firstOrNull { it.isHttps }

    /** The [network] the phone is on, where it is one of the server's [homes]; one over the mobile network never is. */
    fun home(network: NetworkFingerprint.Network?, homes: List<String>): NetworkFingerprint.Network? =
        network?.takeIf { it.canBeHome && it.id in homes }

    /**
     * Whether a connection made to [base] may go on over the [network] the phone is on now: over http only at one of
     * the [homes] that still carries it.
     */
    fun stillUsable(base: HttpUrl, network: NetworkFingerprint.Network?, homes: List<String>): Boolean =
        base.isHttps || home(network, homes)?.carries(base) == true

    /**
     * Whether the phone counts as away from the server's home: the [network] it is on may not use one of its http
     * [addresses], and either none of the [candidates] is left to try, or the user could confirm this network as home.
     */
    fun away(
        addresses: List<HttpUrl>,
        candidates: List<HttpUrl>,
        network: NetworkFingerprint.Network?,
        homes: List<String>,
    ): Boolean {
        val home = home(network, homes)
        val barred = addresses.any { !it.isHttps && home?.carries(it) != true }
        return barred && (candidates.isEmpty() || network?.canBeHome == true)
    }

    fun carried(url: HttpUrl, routes: List<NetworkFingerprint.Route>): Boolean {
        val address = LocalAddress.literal(url.host) ?: return false
        val matching = routes.filter { it.matches(address) }
        val closest = matching.maxOfOrNull { it.length } ?: return false
        return matching.filter { it.length == closest }.all { it.unicast }
    }
}

/**
 * Tells networks apart without access to the location, by their subnet, gateways, DNS servers and search domains. A VPN
 * is a network of its own, which can lead home from anywhere.
 */
class NetworkFingerprint(private val connectivity: ConnectivityManager?) {
    fun current(): Network? {
        val manager = connectivity ?: return null
        val network = manager.activeNetwork ?: return null
        val link = manager.getLinkProperties(network) ?: return null
        val capabilities = manager.getNetworkCapabilities(network)
        val kind = when {
            capabilities == null -> Kind.OTHER
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_VPN) -> Kind.VPN
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> Kind.WIFI
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> Kind.ETHERNET
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> Kind.CELLULAR
            else -> Kind.OTHER
        }
        // The names the fingerprints were first made with, so that home networks stay known.
        val transport = when (kind) {
            Kind.VPN -> "vpn"
            Kind.WIFI -> "wifi"
            Kind.ETHERNET -> "ethernet"
            Kind.CELLULAR -> "cellular"
            Kind.OTHER -> "other"
        }
        val parts = buildList {
            link.linkAddresses.filter { it.address is Inet4Address }.forEach { add("net " + subnet(it)) }
            link.routes.filter { it.isDefaultRoute }.mapNotNull { it.gateway }.filter(::stable)
                .forEach { add("gateway " + it.hostAddress) }
            link.dnsServers.filter(::stable).forEach { add("dns " + it.hostAddress) }
            link.domains?.takeIf { it.isNotBlank() }?.let { add("domains $it") }
        }.sorted()
        if (parts.isEmpty()) return null
        val digest = MessageDigest.getInstance("SHA-256").digest((listOf(transport) + parts).joinToString("\n").toByteArray())
        val routes = if (kind == Kind.VPN) link.routes.map(::route) else emptyList()
        return Network(digest.take(ID_BYTES).joinToString("") { "%02x".format(it) }, kind, routes)
    }

    enum class Kind { WIFI, ETHERNET, VPN, CELLULAR, OTHER }

    data class Network(val id: String, val kind: Kind, val routes: List<Route> = emptyList()) {
        /** A private address over the mobile network leads into the provider's network, never home. */
        val canBeHome: Boolean get() = kind != Kind.CELLULAR

        /** Signing in over http here says it is home. A VPN, which many apps keep up everywhere, needs the user's word. */
        val homeBySignIn: Boolean get() = kind == Kind.WIFI || kind == Kind.ETHERNET

        fun carries(url: HttpUrl): Boolean = kind != Kind.VPN || AddressPolicy.carried(url, routes)
    }

    data class Route(val prefix: InetAddress, val length: Int, val unicast: Boolean = true) {
        fun matches(address: InetAddress): Boolean {
            val own = prefix.address
            val other = address.address
            if (own.size != other.size || length !in 0..own.size * 8) return false
            return (0 until length).all { bit ->
                val mask = 0x80 ushr (bit % 8)
                (own[bit / 8].toInt() and mask) == (other[bit / 8].toInt() and mask)
            }
        }
    }

    private fun route(info: RouteInfo): Route {
        val unicast = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) info.type == RouteInfo.RTN_UNICAST else true
        return Route(info.destination.address, info.destination.prefixLength, unicast)
    }

    private fun subnet(address: LinkAddress): String {
        val bytes = address.address.address
        val length = address.prefixLength
        for (bit in length until bytes.size * 8) {
            bytes[bit / 8] = (bytes[bit / 8].toInt() and (0x80 ushr (bit % 8)).inv()).toByte()
        }
        return "${InetAddress.getByAddress(bytes).hostAddress}/$length"
    }

    private fun stable(address: InetAddress): Boolean = address !is Inet6Address ||
        address.isLinkLocalAddress || (address.address[0].toInt() and 0xfe) == 0xfc

    private companion object {
        const val ID_BYTES = 12
    }
}
