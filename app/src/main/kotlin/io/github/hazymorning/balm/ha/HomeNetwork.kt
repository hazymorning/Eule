package io.github.hazymorning.balm.ha

import android.net.ConnectivityManager
import android.net.LinkAddress
import android.net.NetworkCapabilities
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress
import java.security.MessageDigest

/**
 * Plain http carries the login in the clear, so a server that also has an https address is reached over http only on
 * its home networks; elsewhere the same private address may belong to someone else's device.
 */
object AddressPolicy {
    /** The addresses to try, most preferred first; [home] says whether the phone is on one of the home networks. */
    fun candidates(all: List<HttpUrl>, home: Boolean, last: HttpUrl?): List<HttpUrl> {
        val secure = all.filter { it.isHttps }
        val plain = all.filter { !it.isHttps }
        fun lastFirst(group: List<HttpUrl>) = if (last != null && last in group) listOf(last) + (group - last) else group
        return when {
            // Someone who only gave http addresses chose them for everywhere they reach.
            secure.isEmpty() -> lastFirst(plain)
            home -> lastFirst(plain) + lastFirst(secure)
            else -> lastFirst(secure)
        }
    }

    /**
     * Where the refresh token may go, https first. The connection's own http address follows where http is used at all,
     * as it already gets the access token, but not once it [refused] the login, as another server there would.
     */
    fun refreshBases(connected: HttpUrl, all: List<HttpUrl>, home: Boolean, refused: HttpUrl? = null): List<HttpUrl> {
        val secure = listOf(connected).filter { it.isHttps } + all.filter { it.isHttps && it != connected }
        val plain = !connected.isHttps && connected != refused && (home || secure.isEmpty())
        return if (plain) secure + connected else secure
    }

    /**
     * The address to go by while there is no connection: the [last] one, but not an http one away from [home] while
     * the server has an https address; there the same private address may belong to another device.
     */
    fun fallback(last: HttpUrl?, all: List<HttpUrl>, home: Boolean): HttpUrl? {
        val secure = all.firstOrNull { it.isHttps }
        return if (last != null && (last.isHttps || secure == null || home)) last else secure
    }
}

/**
 * Tells networks apart without access to the location, by their subnet, gateways, DNS servers and search domains;
 * parts that change by themselves, such as addresses from a rotating IPv6 prefix, are left out.
 */
class NetworkFingerprint(private val connectivity: ConnectivityManager?) {
    fun current(): Network? {
        val manager = connectivity ?: return null
        val network = manager.activeNetwork ?: return null
        val link = manager.getLinkProperties(network) ?: return null
        val capabilities = manager.getNetworkCapabilities(network)
        // A VPN hands out the same subnet and DNS on whatever network it runs over, so it never counts as home.
        if (capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_VPN) == true) return null
        val transport = when {
            capabilities == null -> "other"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> "wifi"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> "ethernet"
            capabilities.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> "cellular"
            else -> "other"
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
        return Network(digest.take(ID_BYTES).joinToString("") { "%02x".format(it) }, transport == "cellular")
    }

    data class Network(val id: String, val cellular: Boolean)

    private fun subnet(address: LinkAddress): String {
        val bytes = address.address.address
        val length = address.prefixLength
        for (bit in length until bytes.size * 8) {
            bytes[bit / 8] = (bytes[bit / 8].toInt() and (0x80 ushr (bit % 8)).inv()).toByte()
        }
        return "${InetAddress.getByAddress(bytes).hostAddress}/$length"
    }

    /** IPv4, link-local and unique local addresses stay; global IPv6 addresses follow the provider's prefix. */
    private fun stable(address: InetAddress): Boolean = address !is Inet6Address ||
        address.isLinkLocalAddress || (address.address[0].toInt() and 0xfe) == 0xfc

    private companion object {
        const val ID_BYTES = 12
    }
}

/**
 * Checks whether a local http address leads to the server the connection is logged in to, without sending it a login:
 * only the same server accepts its short-lived signature for a request and answers with the same configuration.
 */
class HomeProbe(client: Lazy<OkHttpClient>, private val connection: HaConnection) {
    // Followed, a redirect would let any device at the address pass the request on to the real server.
    private val http by lazy { client.value.newBuilder().followRedirects(false).followSslRedirects(false).build() }

    suspend fun sameServer(base: HttpUrl): Boolean {
        val config = connection.request(buildJsonObject { put("type", "get_config") }) as? JsonObject ?: return false
        val signed = connection.request(buildJsonObject {
            put("type", "auth/sign_path")
            put("path", CONFIG_PATH)
            put("expires", SIGNATURE_SECONDS)
        }) as? JsonObject ?: return false
        val path = (signed["path"] as? JsonPrimitive)?.contentOrNull ?: return false
        val url = base.resolve(path) ?: return false
        val answer = try {
            withTimeoutOrNull(PROBE_TIMEOUT) {
                http.newCall(Request.Builder().url(url).build()).await().use { response ->
                    if (response.isSuccessful) HaJson.parseToJsonElement(response.body.string()) as? JsonObject else null
                }
            }
        } catch (e: IOException) {
            null
        } catch (e: IllegalArgumentException) {
            null
        } ?: return false
        return config[IDENTITY.first()] != null && IDENTITY.all { config[it] == answer[it] }
    }

    private companion object {
        const val CONFIG_PATH = "/api/config"
        const val SIGNATURE_SECONDS = 10
        const val PROBE_TIMEOUT = 4_000L
        val IDENTITY = listOf("location_name", "latitude", "longitude", "elevation", "time_zone", "version", "config_dir")
    }
}
