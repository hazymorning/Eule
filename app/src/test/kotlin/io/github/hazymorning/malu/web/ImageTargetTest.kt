package io.github.hazymorning.malu.web

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.ServerSocket
import java.net.SocketTimeoutException
import java.util.concurrent.TimeUnit

class ImageTargetTest {
    @Test
    fun aPictureOverHttpOrHttpsIsFetchedAsAddressed() {
        val home = "http://192.168.1.65:9925/api/media/recipes/a31f/images/min-original.webp?version=GZGR"
        assertEquals(home, imageTarget(home).toString())
        assertEquals("https://example.org/a.png", imageTarget(" https://example.org/a.png ").toString())
    }

    @Test
    fun anythingElseIsRefused() {
        for (source in listOf(null, "", "javascript:alert(1)", "file:///data/data/x", "content://media/1", "data:image/png;base64,AA", "ftp://example.org/a.png", "/api/x.png")) {
            assertNull(source, imageTarget(source))
        }
    }

    @Test
    fun aPictureReachesServersAtHomeAndBeyondButNeverThePhoneItself() {
        for (address in listOf("127.0.0.1", "127.1.2.3", "::1", "0.0.0.0", "169.254.10.1", "fe80::1", "::ffff:127.0.0.1")) {
            assertTrue(address, onThePhone(InetAddress.getByName(address)))
        }
        // For a phone that holds none of them, whatever addresses the machine that runs the test holds; whether the
        // phone holds one is BeyondThePhoneTest's to check.
        val machine = NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .filterNot { it.isLoopbackAddress || it.isLinkLocalAddress }
        for (address in listOf("192.168.1.65", "10.0.0.2", "93.184.216.34", "2001:db8::1").map(InetAddress::getByName) + machine) {
            assertFalse(address.toString(), onThePhone(address) { false })
        }
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            assertThrows(ConnectException::class.java) {
                BeyondThePhone.createSocket().use { it.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), server.localPort)) }
            }
        }
    }

    @Test
    fun aPictureNeverReachesThePhoneThroughAProxy() {
        // A proxy app on the phone, and a service on the phone that a picture's address names.
        val here = InetAddress.getLoopbackAddress()
        ServerSocket(0, 1, here).use { proxy ->
            ServerSocket(0, 1, here).use { service ->
                val base = OkHttpClient.Builder().proxy(Proxy(Proxy.Type.SOCKS, proxy.localSocketAddress))
                    .connectTimeout(1, TimeUnit.SECONDS).build()
                val picture = Request.Builder().url("http://${here.hostAddress}:${service.localPort}/a.png").build()
                assertThrows(IOException::class.java) { beyondThePhone(base).newCall(picture).execute().close() }
                for (listener in listOf(proxy, service)) {
                    listener.soTimeout = 200
                    assertThrows("nothing reached the phone", SocketTimeoutException::class.java) { listener.accept().close() }
                }
            }
        }
    }
}
