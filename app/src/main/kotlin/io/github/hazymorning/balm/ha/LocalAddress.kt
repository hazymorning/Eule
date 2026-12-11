package io.github.hazymorning.balm.ha

import okhttp3.HttpUrl
import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

/**
 * Plain http is only used inside the home network; anything that leaves it needs https. An address counts as
 * local when its name can only exist there, or when every address it resolves to is private.
 */
object LocalAddress {
    private val localSuffixes = listOf(".local", ".lan", ".home", ".home.arpa", ".internal", ".localdomain")
    private val ipv4 = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")

    fun allowed(url: HttpUrl): Boolean = url.isHttps || isLocal(url.host)

    /** May look the host up in DNS: call it off the main thread. */
    fun isLocal(host: String): Boolean {
        val name = host.lowercase().trimEnd('.')
        if (name == "localhost" || localSuffixes.any { name.endsWith(it) }) return true
        val literal = ipv4.matches(name) || name.contains(':')
        if (!literal && !name.contains('.')) return true
        val addresses = try {
            InetAddress.getAllByName(name).toList()
        } catch (e: Exception) {
            return false
        }
        return addresses.isNotEmpty() && addresses.all(::isPrivate)
    }

    private fun isPrivate(address: InetAddress): Boolean = when {
        address.isLoopbackAddress || address.isLinkLocalAddress || address.isSiteLocalAddress -> true
        address is Inet4Address -> {
            val bytes = address.address
            val first = bytes[0].toInt() and 0xff
            val second = bytes[1].toInt() and 0xff
            first == 100 && second in 64..127
        }
        address is Inet6Address -> (address.address[0].toInt() and 0xfe) == 0xfc
        else -> false
    }
}
