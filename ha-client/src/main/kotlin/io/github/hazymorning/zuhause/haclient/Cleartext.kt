package io.github.hazymorning.zuhause.haclient

import okhttp3.Dns
import java.net.InetAddress
import java.net.UnknownHostException

/** Whether plain http may go to [resolved] on a route of [kind] (S10): local addresses on local routes only. */
internal fun cleartextAllowed(resolved: InetAddress, kind: RouteKind): Boolean =
    when {
        resolved.isLoopbackAddress -> true
        resolved.isLocal() -> kind != RouteKind.Cellular
        resolved.isSharedSpace() -> kind == RouteKind.Vpn
        else -> false
    }

/**
 * The one name lookup of this module: on [route], and for plain http only to addresses [cleartextAllowed]
 * permits. OkHttp connects to the addresses returned here, so a second answer cannot swap them.
 */
internal class RouteDns(private val route: Route, private val isCleartext: Boolean) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        val resolved = Address.literal(hostname)?.let(::listOf) ?: route.resolve(hostname)
        val allowed = if (isCleartext) resolved.filter { cleartextAllowed(it, route.kind) } else resolved
        return allowed.ifEmpty { throw UnknownHostException("No allowed address for $hostname") }
    }
}
