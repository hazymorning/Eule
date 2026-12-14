package io.github.hazymorning.malu.ha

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

    /** May look the host up in DNS: call it off the main thread. */
    fun allowed(url: HttpUrl): Boolean = url.isHttps || isLocal(url.host)

    private fun isLocal(host: String): Boolean {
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

    /** Whether [host] is local by its name alone: unlike [isLocal] it never asks DNS, which a network may answer at will. */
    fun isLocalName(host: String): Boolean {
        val name = host.lowercase().trimEnd('.')
        if (name == "localhost" || localSuffixes.any { name.endsWith(it) }) return true
        if (!name.contains(':') && !ipv4.matches(name)) return !name.contains('.')
        return literal(name)?.let(::isPrivate) == true
    }

    /**
     * The address [host] writes out, or null for a name or for what is no address; never asks DNS. Only the usual way
     * of writing an address counts: the phone may take another, such as one with a dot at the end or a part with a
     * leading zero, for a name to look up or for a different address.
     */
    fun literal(host: String): InetAddress? {
        val name = host.lowercase()
        return when {
            name.contains(':') -> runCatching { InetAddress.getByName(name) }.getOrNull()
            ipv4.matches(name) -> name.split('.').takeIf { parts -> parts.none { it.length > 1 && it.startsWith('0') } }
                ?.map(String::toInt)?.takeIf { parts -> parts.all { it <= 255 } }
                ?.let { parts -> InetAddress.getByAddress(ByteArray(4) { parts[it].toByte() }) }
            else -> null
        }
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
