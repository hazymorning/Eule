package io.github.hazymorning.malu.ha

import io.github.hazymorning.malu.data.Server
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import okio.ByteString.Companion.toByteString
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException
import java.net.InetAddress

class ServerTrustTest {
    private val server = MockWebServer()

    /** A certificate no authority signed, under a name that is not the server's address. */
    private val own = HeldCertificate.Builder().commonName("homeassistant").build()

    @Before
    fun start() {
        server.useHttps(HandshakeCertificates.Builder().heldCertificate(own).build().sslSocketFactory())
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse.Builder().body("ok").build()
        }
        server.start()
    }

    @After
    fun stop() {
        server.close()
    }

    private fun fetch(trust: ServerTrust): String =
        httpClient(trust).newCall(Request.Builder().url(server.url("/")).build()).execute().use { it.body.string() }

    @Test
    fun aServersOwnCertificateIsRefusedUntilTheUserTrustsIt() {
        val trust = ServerTrust { emptyList() }
        val url = server.url("/")
        assertNull(assertThrows(IOException::class.java) { fetch(trust) }.certificateChange())
        val shown = trust.refusal(url)
        assertEquals(own.certificate, shown)
        assertNull(trust.refusal(url))
        trust.accept(url, own.certificate)
        assertEquals("ok", fetch(trust))
        assertEquals(setOf(TrustedCertificate(url.host, url.port, ServerTrust.sha256(own.certificate))), trust.accepted())
        trust.forgetAccepted()
        assertThrows(IOException::class.java) { fetch(trust) }
    }

    @Test
    fun aTrustedCertificateCountsOnlyAtItsOwnHostAndPort() {
        val url = server.url("/")
        val trust = ServerTrust { listOf(TrustedCertificate(url.host, url.port, ServerTrust.sha256(own.certificate))) }
        assertEquals("ok", fetch(trust))
        assertTrue(trust.trusts(url.host, url.port, own.certificate))
        assertFalse(trust.trusts(url.host, url.port + 1, own.certificate))
        assertFalse(trust.trusts("homeassistant.local", url.port, own.certificate))
        assertFalse(trust.trusts(url.host, url.port, HeldCertificate.Builder().commonName("homeassistant").build().certificate))
    }

    @Test
    fun anotherCertificateAtATrustedAddressIsRefusedAsAChange() {
        val url = server.url("/")
        val before = HeldCertificate.Builder().commonName("homeassistant").build()
        val trust = ServerTrust { listOf(TrustedCertificate(url.host, url.port, ServerTrust.sha256(before.certificate))) }
        val change = assertThrows(IOException::class.java) { fetch(trust) }.certificateChange()
        assertEquals(url.host, change?.host)
        assertEquals(url.port, change?.port)
        assertEquals(own.certificate, change?.certificate)
        assertEquals(own.certificate, trust.refusal(url))
        val elsewhere = ServerTrust { listOf(TrustedCertificate(url.host, url.port + 1, ServerTrust.sha256(before.certificate))) }
        assertNull(assertThrows(IOException::class.java) { fetch(elsewhere) }.certificateChange())
    }

    @Test
    fun aChangeIsToldThoughAnotherAddressOfTheHostFailedFirst() {
        val url = server.url("/")
        val before = HeldCertificate.Builder().commonName("homeassistant").build()
        val trust = ServerTrust { listOf(TrustedCertificate(url.host, url.port, ServerTrust.sha256(before.certificate))) }
        // Nothing listens at the first address, as with a server that has an IPv6 address but listens on IPv4 only.
        val client = httpClient(trust).newBuilder().dns { listOf(InetAddress.getByName("127.0.0.2"), server.socketAddress.address) }.build()
        val failure = assertThrows(IOException::class.java) { client.newCall(Request.Builder().url(url).build()).execute() }
        assertEquals(own.certificate, failure.certificateChange()?.certificate)
        assertEquals(own.certificate, trust.refusal(url))
    }

    @Test
    fun theFingerprintIsTheCertificatesSha256InPairsEightToALine() {
        val lines = ServerTrust.fingerprint(own.certificate).lines()
        assertEquals(4, lines.size)
        assertTrue(lines.all { Regex("([0-9A-F]{2}:){7}[0-9A-F]{2}").matches(it) })
        val expected = own.certificate.encoded.toByteString().sha256().hex()
        assertEquals(expected, ServerTrust.sha256(own.certificate))
        assertEquals(expected, lines.joinToString("").replace(":", "").lowercase())
    }

    @Test
    fun aServerKeepsTheCertificatesTrustedForItsAddressesEachInPlaceOfAnEarlierOne() {
        val stored = Server(
            url = "https://192.168.1.20:8123/",
            externalUrl = "https://ha.example.org/",
            certificates = listOf(TrustedCertificate("192.168.1.20", 8123, "old"), TrustedCertificate("ha.example.org", 443, "kept")),
        )
        val trusted = setOf(TrustedCertificate("192.168.1.20", 8123, "new"), TrustedCertificate("elsewhere.example", 443, "other"))
        val next = stored.trusting(trusted)
        assertEquals(
            listOf(TrustedCertificate("192.168.1.20", 8123, "new"), TrustedCertificate("ha.example.org", 443, "kept")),
            next.certificates,
        )
        assertSame(stored, stored.trusting(emptySet()))
        assertEquals(next, HaJson.decodeFromString(Server.serializer(), HaJson.encodeToString(Server.serializer(), next)))
    }
}
