package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable
import java.net.Inet4Address
import java.net.InetAddress
import java.net.URI
import java.net.URISyntaxException
import java.net.UnknownHostException

/** Where the server is reached. [host] is lowercase, an IPv6 literal without brackets. */
@Serializable
@ConsistentCopyVisibility
public data class Address internal constructor(
    public val isHttps: Boolean,
    public val host: String,
    public val port: Int,
) {
    /** `scheme://host[:port]`, the port left out when it is the scheme's default. */
    public val origin: String
        get() {
            val scheme = if (isHttps) HTTPS else HTTP
            val authority = if (':' in host) "[$host]" else host
            return if (port == defaultPort(isHttps)) "$scheme://$authority" else "$scheme://$authority:$port"
        }

    /** A loopback, private or link-local IP literal, a 100.64/10 literal, a single-label name or a home name. */
    internal val isLocal: Boolean get() = isLocalHost(host)

    override fun toString(): String = origin

    public companion object {
        /** An address the user entered, with the addresses to probe for it in order (S4). */
        public fun parse(text: String): ParsedAddress {
            val parts = addressPattern.matchEntire(text.trim())?.groupValues
            val scheme = parts?.run { get(1).lowercase() }.orEmpty()
            val host = parts?.let { it[2].ifEmpty { it[3] }.lowercase() }.orEmpty()
            val portText = parts?.get(4).orEmpty()
            val port = portText.toIntOrNull()?.takeIf { it in 1..MAX_PORT }
            val isValid = parts != null && isValidHost(host) && (portText.isEmpty() || port != null)
            return when {
                !isValid -> ParsedAddress.Invalid
                scheme == HTTP && !isLocalHost(host) -> ParsedAddress.NeedsHttps
                else -> ParsedAddress.Valid(probeOrder(scheme, host, port))
            }
        }

        /** The scheme, host and port of a URL the server gives, such as `http://192.168.1.10:8123`. */
        internal fun fromUrl(url: String): Address? {
            val uri =
                try {
                    URI(url.trim())
                } catch (_: URISyntaxException) {
                    null
                }
            val scheme = uri?.scheme?.lowercase()
            val host = uri?.host?.run { removeSurrounding(prefix = "[", suffix = "]").lowercase() }
            val port = uri?.port.takeUnless { it == -1 } ?: defaultPort(scheme == HTTPS)
            val isWeb = scheme == HTTP || scheme == HTTPS
            return if (host != null && isWeb) Address(scheme == HTTPS, host, port) else null
        }

        /** The address of an IP literal, without a name lookup; null for a name. */
        internal fun literal(host: String): InetAddress? {
            val isIpv4 = ipv4Pattern.matches(host) && host.split('.').all { it.toInt() <= BYTE }
            return if (isIpv4 || ':' in host) parsedLiteral(host) else null
        }
    }
}

/** Home Assistant's `is_local`: loopback, private or link-local. */
internal fun InetAddress.isLocal(): Boolean {
    val isPrivate =
        if (this is Inet4Address) {
            isSiteLocalAddress
        } else {
            address[0].toInt() and UNIQUE_LOCAL_MASK ==
                UNIQUE_LOCAL_PREFIX
        }
    return isLoopbackAddress || isLinkLocalAddress || isPrivate
}

/** 100.64/10, the shared address space that VPNs such as Tailscale use. */
internal fun InetAddress.isSharedSpace(): Boolean =
    this is Inet4Address &&
        address[0].toInt() and BYTE == SHARED_FIRST &&
        address[1].toInt() and SHARED_SECOND_MASK == SHARED_SECOND

// For a literal, InetAddress makes no name lookup.
private fun parsedLiteral(host: String): InetAddress? =
    try {
        InetAddress.getByName(host)
    } catch (_: UnknownHostException) {
        null
    }

private fun isLocalHost(host: String): Boolean {
    val literal = Address.literal(host)
    return when {
        literal != null -> literal.isLocal() || literal.isSharedSpace()
        '.' !in host -> true
        else -> localSuffixes.any { host.endsWith(it) }
    }
}

private fun isValidHost(host: String): Boolean {
    val isName = ':' !in host && namePattern.matches(host)
    return host.isNotEmpty() && (isName || Address.literal(host) != null)
}

private fun probeOrder(scheme: String, host: String, port: Int?): List<Address> {
    val isLocal = isLocalHost(host)
    return when {
        scheme.isNotEmpty() -> listOf(Address(scheme == HTTPS, host, port ?: defaultPort(scheme == HTTPS)))
        port != null && isLocal -> listOf(Address(false, host, port), Address(true, host, port))
        port != null -> listOf(Address(true, host, port))
        isLocal -> localProbeOrder(host)
        else -> listOf(Address(true, host, HTTPS_PORT), Address(true, host, HOME_ASSISTANT_PORT))
    }
}

private fun localProbeOrder(host: String): List<Address> =
    listOf(
        Address(false, host, HOME_ASSISTANT_PORT),
        Address(true, host, HOME_ASSISTANT_PORT),
        Address(true, host, HTTPS_PORT),
        Address(false, host, HTTP_PORT),
    )

private fun defaultPort(isHttps: Boolean): Int = if (isHttps) HTTPS_PORT else HTTP_PORT

private val addressPattern =
    Regex(
        """(?:(https?)://)?(?:\[([0-9A-Fa-f:.]+)]|([^/:?#\[\]\s]+))(?::(\d+))?(?:[/?#].*)?""",
        RegexOption.IGNORE_CASE,
    )
private val ipv4Pattern = Regex("""\d{1,3}(?:\.\d{1,3}){3}""")
private val namePattern = Regex("""[a-z0-9]([a-z0-9-]*[a-z0-9])?(\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*\.?""")
private val localSuffixes = listOf(".local", ".home.arpa", ".internal")

private const val HTTP = "http"
private const val HTTPS = "https"
private const val HTTP_PORT = 80
private const val HTTPS_PORT = 443
private const val HOME_ASSISTANT_PORT = 8123
private const val MAX_PORT = 65_535
private const val BYTE = 0xFF
private const val UNIQUE_LOCAL_MASK = 0xFE
private const val UNIQUE_LOCAL_PREFIX = 0xFC
private const val SHARED_FIRST = 100
private const val SHARED_SECOND_MASK = 0xC0
private const val SHARED_SECOND = 64
