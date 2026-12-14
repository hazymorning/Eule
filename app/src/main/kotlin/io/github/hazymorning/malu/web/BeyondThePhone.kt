package io.github.hazymorning.malu.web

import okhttp3.OkHttpClient
import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Proxy
import java.net.Socket
import java.net.SocketAddress
import java.net.SocketException
import javax.net.SocketFactory

/**
 * Sockets that reach any server but the phone itself. A picture's address may come from anyone, such as a cover that
 * a guest's phone casts; it, and every address it redirects to, must not reach the services on the phone. Checked as
 * the socket connects, so that neither a name that resolves to the phone nor an address in another notation slips by.
 */
internal object BeyondThePhone : SocketFactory() {
    override fun createSocket(): Socket = Guarded()

    override fun createSocket(host: String, port: Int): Socket = Guarded().apply { connect(InetSocketAddress(host, port)) }

    override fun createSocket(host: String, port: Int, localHost: InetAddress?, localPort: Int): Socket =
        Guarded().apply {
            bind(InetSocketAddress(localHost, localPort))
            connect(InetSocketAddress(host, port))
        }

    override fun createSocket(host: InetAddress, port: Int): Socket = Guarded().apply { connect(InetSocketAddress(host, port)) }

    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress?, localPort: Int): Socket =
        Guarded().apply {
            bind(InetSocketAddress(localAddress, localPort))
            connect(InetSocketAddress(address, port))
        }

    private class Guarded : Socket() {
        override fun connect(endpoint: SocketAddress, timeout: Int) {
            val address = (endpoint as? InetSocketAddress)?.address
            if (address == null || onThePhone(address)) throw ConnectException("Not beyond the phone: $endpoint")
            super.connect(endpoint, timeout)
        }
    }
}

/**
 * A client like [base] whose connections reach any server but the phone itself. It connects straight to each server,
 * never through a proxy: the guard would then see only the proxy's address, and a SOCKS proxy passes it by altogether,
 * while the proxy reaches whatever the address names, such as the phone in the Wi-Fi.
 */
internal fun beyondThePhone(base: OkHttpClient): OkHttpClient =
    base.newBuilder().proxy(Proxy.NO_PROXY).socketFactory(BeyondThePhone).build()

/**
 * Whether connecting to [address] reaches the phone itself or only its own link, rather than a server. The phone's own
 * address in each of its networks, such as in the Wi-Fi, a VPN or of its hotspot, reaches the services on it too; [own]
 * tells those, so that a test can name a phone apart from the machine it runs on.
 */
internal fun onThePhone(address: InetAddress, own: (InetAddress) -> Boolean = ::ownAddress): Boolean =
    address.isLoopbackAddress || address.isAnyLocalAddress || address.isLinkLocalAddress || address.isMulticastAddress ||
        own(address)

// Where the phone's addresses cannot be read, none counts as beyond it.
private fun ownAddress(address: InetAddress): Boolean =
    try {
        NetworkInterface.getByInetAddress(address) != null
    } catch (e: SocketException) {
        true
    }
