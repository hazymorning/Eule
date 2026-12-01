package io.github.hazymorning.zuhause.haclient

import java.net.Inet4Address
import java.net.InetAddress

/**
 * The addresses to try for [signIn], in order (S9.2). Empty with no route, and empty on a local route while the
 * server may still announce itself there ([discoveryWindowOver] false).
 */
internal fun candidates(
    signIn: SignIn,
    routes: Routes,
    announcements: List<Announcement>,
    localNetworkAllowed: Boolean,
    discoveryWindowOver: Boolean,
): List<AddressCandidate> =
    candidates(
        server = signIn.server,
        isHomeOnly = signIn.isHomeOnly,
        routes = routes,
        announcements = announcements,
        localNetworkAllowed = localNetworkAllowed,
        discoveryWindowOver = discoveryWindowOver,
    )

/** The addresses to try for [server], as for a sign-in; a revocation, which has no sign-in, uses this. */
@Suppress("LongParameterList") // The inputs of the ranking, all of them.
internal fun candidates(
    server: Server,
    isHomeOnly: Boolean,
    routes: Routes,
    announcements: List<Announcement>,
    localNetworkAllowed: Boolean,
    discoveryWindowOver: Boolean,
): List<AddressCandidate> {
    val local = routes.local?.takeIf { localNetworkAllowed }
    val internet = routes.internet
    val isExternalAllowed = !isHomeOnly
    val external =
        if (internet == null || !isExternalAllowed) {
            emptyList()
        } else {
            server.externalAddresses.map { it.via(internet, AddressProof.Proven) }
        }
    val vpn = internet?.takeIf { it.kind == RouteKind.Vpn && localNetworkAllowed }
    val announcement = local?.let { route -> announcements.find { it.isOf(server) && it.isOn(route) } }
    val assumed = local?.let { server.internalAddress?.via(it, AddressProof.Assumed, isInternal = true) }
    return when {
        local == null -> external + viaVpn(server, vpn)
        announcement != null -> announced(announcement, local) + external
        server.id == null -> listOfNotNull(assumed) + external
        !discoveryWindowOver -> emptyList()
        else -> unannounced(server = server, isHomeOnly = isHomeOnly, local = local, external = external)
    }
}

/** The first private IPv4, else unique-local IPv6, else IPv4 link-local address of an announcement (S5.1). */
internal fun announcedLiteral(addresses: List<InetAddress>): InetAddress? {
    val (ipv4, ipv6) = addresses.partition { it is Inet4Address }
    return ipv4.firstOrNull { it.isSiteLocalAddress }
        ?: ipv6.firstOrNull { address ->
            address.isLocal() && !address.isLinkLocalAddress && !address.isLoopbackAddress
        }
        ?: ipv4.firstOrNull { it.isLinkLocalAddress }
}

internal fun Announcement.isOf(server: Server): Boolean = server.id != null && text("uuid") == server.id.value

/** Seen on [route]; an announcement without a route (below API 33) counts as seen on the current local route. */
internal fun Announcement.isOn(route: Route): Boolean = routeId == null || routeId == route.id

/** The announced home address of S5.1, as http on the announced port. */
internal fun Announcement.literalAddress(): Address? = announcedLiteral(hostAddresses)?.let(::addressOf)

/** The address of an announced host address, as http on the announced port. */
internal fun Announcement.addressOf(hostAddress: InetAddress): Address =
    Address(isHttps = false, host = hostAddress.hostAddress.substringBefore('%').lowercase(), port = port)

private fun announced(announcement: Announcement, local: Route): List<AddressCandidate> {
    val https = announcement.toServer()?.internalAddress?.takeIf { it.isHttps }
    val http = announcement.literalAddress()
    return listOfNotNull(https, http).map { it.via(local, AddressProof.Proven, isInternal = true) }
}

// Away, a VPN may still reach the home address.
private fun viaVpn(server: Server, vpn: Route?): List<AddressCandidate> {
    val internal = server.internalAddress
    val proof =
        when {
            internal?.isHttps == true -> AddressProof.Proven
            server.id == null -> AddressProof.Assumed
            else -> AddressProof.Unproven
        }
    return listOfNotNull(vpn?.let { internal?.via(it, proof, isInternal = true) })
}

// At home, but the server has not announced itself: a plain-http home address may be a foreign network's (S9.2).
private fun unannounced(
    server: Server,
    isHomeOnly: Boolean,
    local: Route,
    external: List<AddressCandidate>,
): List<AddressCandidate> {
    val internal = server.internalAddress
    val https = internal?.takeIf { it.isHttps }?.via(local, AddressProof.Proven, isInternal = true)
    val isHttpAllowed = external.isEmpty() || isHomeOnly
    val http = internal?.takeIf { !it.isHttps && isHttpAllowed }?.via(local, AddressProof.Unproven, isInternal = true)
    return listOfNotNull(https) + external + listOfNotNull(http)
}

private fun Address.via(route: Route, proof: AddressProof, isInternal: Boolean = false): AddressCandidate =
    AddressCandidate(address = this, route = route, proof = proof, isInternal = isInternal)
