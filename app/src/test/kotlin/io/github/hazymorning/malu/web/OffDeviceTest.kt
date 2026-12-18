package io.github.hazymorning.malu.web

import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertFalse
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

class OffDeviceTest {
    @Test
    fun everyAddressOfTheDeviceItselfIsOnTheDevice() {
        val own = NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
        assertTrue(own.isNotEmpty())
        for (address in own) assertTrue(address.toString(), isOnDevice(address))
        assertFalse(isOnDevice(InetAddress.getByName("8.8.8.8")))
    }

    @Test
    fun aPictureReachesServersAtHomeAndBeyondButNeverTheDeviceItself() {
        for (address in listOf("127.0.0.1", "127.1.2.3", "::1", "0.0.0.0", "169.254.10.1", "fe80::1", "::ffff:127.0.0.1")) {
            assertTrue(address, isOnDevice(InetAddress.getByName(address)))
        }
        val machine = NetworkInterface.getNetworkInterfaces().toList().flatMap { it.inetAddresses.toList() }
            .filterNot { it.isLoopbackAddress || it.isLinkLocalAddress }
        for (address in listOf("192.168.1.65", "10.0.0.2", "93.184.216.34", "2001:db8::1").map(InetAddress::getByName) + machine) {
            assertFalse(address.toString(), isOnDevice(address) { false })
        }
        ServerSocket(0, 1, InetAddress.getLoopbackAddress()).use { server ->
            assertThrows(ConnectException::class.java) {
                OffDeviceSocketFactory.createSocket().use { it.connect(InetSocketAddress(InetAddress.getLoopbackAddress(), server.localPort)) }
            }
        }
    }

    @Test
    fun aPictureNeverReachesTheDeviceThroughAProxy() {
        val here = InetAddress.getLoopbackAddress()
        ServerSocket(0, 1, here).use { proxy ->
            ServerSocket(0, 1, here).use { service ->
                val base = OkHttpClient.Builder().proxy(Proxy(Proxy.Type.SOCKS, proxy.localSocketAddress))
                    .connectTimeout(1, TimeUnit.SECONDS).build()
                val picture = Request.Builder().url("http://${here.hostAddress}:${service.localPort}/a.png").build()
                assertThrows(IOException::class.java) { offDeviceClient(base).newCall(picture).execute().close() }
                for (listener in listOf(proxy, service)) {
                    listener.soTimeout = 200
                    assertThrows("nothing reached the device", SocketTimeoutException::class.java) { listener.accept().close() }
                }
            }
        }
    }
}
