package io.github.hazymorning.malu.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.ServerSocket

class ImageTargetTest {
    @Test
    fun aPictureOverHttpOrHttpsIsFetchedAsAddressed() {
        val home = "http://192.168.178.65:9925/api/media/recipes/a31f/images/min-original.webp?version=GZGR"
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
        for (address in listOf("192.168.178.65", "10.0.0.2", "93.184.216.34", "2001:db8::1")) {
            assertFalse(address, onThePhone(InetAddress.getByName(address)))
        }
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            assertThrows(ConnectException::class.java) {
                BeyondThePhone.createSocket().use { it.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), server.localPort)) }
            }
        }
    }
}
