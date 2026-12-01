package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.InetAddress
import java.net.UnknownHostException
import javax.net.SocketFactory

class AddressTest {
    @Test
    fun `an image at an origin OkHttp cannot read is null, not a crash`() {
        val scoped = Address(isHttps = false, host = "fe80::1%wlan0", port = 8123)
        val client = OkHttpClient()
        val image = runBlocking { client.image(address = scoped, path = "/api/image/1", accessToken = "access") }
        assertNull(image)
    }

    @Test
    fun `an entered address is probed with the likeliest scheme and port first`() {
        val ip = listOf("$INTERNAL", "https://192.168.1.10:8123", "https://192.168.1.10", "http://192.168.1.10")
        assertEquals(ip, probes("192.168.1.10"))
        assertEquals(listOf(AWAY, "$AWAY:8123"), probes(" HA.example.com/lovelace "))
        val local = listOf("http://homeassistant.local:8124", "https://homeassistant.local:8124")
        assertEquals(local, probes("homeassistant.local:8124"))
        assertEquals(listOf("http://[fd00::1]:8123", "https://[fd00::1]:8123"), probes("[fd00::1]:8123"))
        assertEquals(ParsedAddress.NeedsHttps, Address.parse("http://ha.example.com"))
        assertEquals(ParsedAddress.Invalid, Address.parse("http://ha example"))
        assertEquals(ParsedAddress.Invalid, Address.parse("ha.example.com:70000"))
    }

    @Test
    fun `cleartext goes only to local addresses on local routes`() {
        val kinds = listOf(RouteKind.Local, RouteKind.Vpn, RouteKind.Cellular)
        val rows =
            mapOf(
                "127.0.0.1" to listOf(true, true, true),
                "192.168.1.10" to listOf(true, true, false),
                "fe80::1" to listOf(true, true, false),
                "100.101.102.103" to listOf(false, true, false),
                "8.8.8.8" to listOf(false, false, false),
            )
        for ((address, allowed) in rows) {
            assertEquals(address, allowed, kinds.map { cleartextAllowed(InetAddress.getByName(address), it) })
        }
    }

    @Test
    fun `the client id is the origin with the package, or loopback for a public IP`() {
        val local = request(Address(false, "192.168.1.10", 8123))
        assertEquals("http://192.168.1.10:8123/$PACKAGE", local.clientId)
        assertEquals("http://127.0.0.1/$PACKAGE", request(Address(true, "203.0.113.7", 443)).clientId)
        assertTrue(local.pageUri.startsWith("$INTERNAL/auth/authorize?response_type=code&client_id=http%3A"))
        val state = local.pageUri.substringAfter("state=").substringBefore('&')
        assertTrue(local.match("${local.clientId}?code=abc&state=$state&storeToken=true") is RedirectMatch.Code)
        assertEquals(RedirectMatch.StateMismatch, local.match("${local.clientId}?code=abc&state=other"))
        assertEquals(RedirectMatch.None, local.match("http://192.168.1.10:8123/auth/authorize?state=$state"))
    }

    @Test
    fun `a malformed link is no redirect, and a malformed redirect is not ours`() {
        val local = request(Address(false, "192.168.1.10", 8123))
        assertEquals(RedirectMatch.None, local.match("http://192.168.1.10:8123/help?q=100%"))
        assertEquals(RedirectMatch.StateMismatch, local.match("${local.clientId}?code=%zz&state=x"))
    }

    @Test
    fun `candidates rank proven home addresses first and try an unproven one only without another way`() {
        val routes = Routes(local = route(1, RouteKind.Local), internet = route(2, RouteKind.Cellular))
        val seen =
            Announcement(
                properties = mapOf("uuid" to "id".toByteArray()),
                hostAddresses = listOf(InetAddress.getByName("192.168.1.20")),
                port = 8123,
                routeId = 1,
            )
        assertEquals(emptyList<String>(), candidates(HOME, Routes(local = null, internet = null)))
        assertEquals(listOf("$AWAY Proven"), candidates(HOME, routes.copy(local = null)))
        assertEquals(listOf("http://192.168.1.20:8123 Proven", "$AWAY Proven"), candidates(HOME, routes, listOf(seen)))
        assertEquals(emptyList<String>(), candidates(HOME, routes, isWindowOver = false))
        assertEquals(listOf("$AWAY Proven"), candidates(HOME, routes))
        val homeOnly = HOME.copy(externalAddresses = emptyList())
        assertEquals(listOf("$INTERNAL Unproven"), candidates(homeOnly, routes.copy(internet = null)))
        assertEquals(listOf("$INTERNAL Assumed", "$AWAY Proven"), candidates(HOME.copy(id = null), routes))
    }

    @Test
    fun `a revocation goes to the home address only once the server has announced itself there`() {
        val routes = Routes(local = route(1, RouteKind.Local), internet = route(2, RouteKind.Cellular))
        val revocation =
            Revocation(
                refreshToken = "refresh",
                clientId = "client",
                internalAddress = HOME.internalAddress,
                externalAddresses = HOME.externalAddresses,
                lastUsedAt = 0,
                serverId = HOME.id,
            )
        assertEquals(listOf("$AWAY Proven"), candidates(revocation.server, routes))
    }

    private fun candidates(
        server: Server,
        routes: Routes,
        announcements: List<Announcement> = emptyList(),
        isWindowOver: Boolean = true,
    ): List<String> =
        candidates(
            signIn = signIn(server),
            routes = routes,
            announcements = announcements,
            localNetworkAllowed = true,
            discoveryWindowOver = isWindowOver,
        ).map { "${it.address} ${it.proof}" }

    private fun request(origin: Address) =
        SignInRequest.create(origin = origin, routeId = 1, bindsToHome = true, packageName = PACKAGE, server = null)

    private fun probes(text: String): List<String> =
        (Address.parse(text) as ParsedAddress.Valid).probeOrder.map { it.origin }
}

internal fun signIn(server: Server, expiresAt: Long = Long.MAX_VALUE, accessToken: String = "access"): SignIn =
    SignIn(
        server = server,
        clientId = "http://127.0.0.1:8123/$PACKAGE",
        method = "homeassistant",
        isLocalOnly = false,
        refreshToken = "refresh",
        accessToken = accessToken,
        accessTokenExpiresAt = expiresAt,
        lastUsedAt = System.currentTimeMillis(),
    )

// Resolves only the loopback address, so no test asks a name server.
internal fun route(id: Long, kind: RouteKind) =
    Route(id = id, kind = kind, socketFactory = SocketFactory.getDefault()) { host ->
        if (host == LOOPBACK) listOf(InetAddress.getLoopbackAddress()) else throw UnknownHostException(host)
    }

private const val PACKAGE = "io.github.hazymorning.zuhause"
private const val LOOPBACK = "127.0.0.1"
private const val INTERNAL = "http://192.168.1.10:8123"
private const val AWAY = "https://ha.example.com"
private val HOME =
    Server(
        id = ServerId("id"),
        homeName = "Home",
        internalAddress = Address(false, "192.168.1.10", 8123),
        externalAddresses = listOf(Address(true, "ha.example.com", 443)),
    )
