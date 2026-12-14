package io.github.hazymorning.malu.web

import java.net.ConnectException
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.SocketAddress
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

/** Whether connecting to [address] reaches the phone itself or only its own link, rather than a server. */
internal fun onThePhone(address: InetAddress): Boolean =
    address.isLoopbackAddress || address.isAnyLocalAddress || address.isLinkLocalAddress || address.isMulticastAddress
