package io.github.hazymorning.zuhause.haclient

import java.net.InetAddress

/** One server as discovery sees it: its TXT [properties], addresses, port, and the route it was seen on. */
public data class Announcement(
    public val properties: Map<String, ByteArray?>,
    public val hostAddresses: List<InetAddress>,
    public val port: Int,
    public val routeId: Long?,
)
