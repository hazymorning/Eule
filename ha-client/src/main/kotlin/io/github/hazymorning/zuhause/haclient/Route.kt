package io.github.hazymorning.zuhause.haclient

import java.net.InetAddress
import javax.net.SocketFactory

/** A phone network: on Android, [id] is its network handle and the factory and lookup are its own. */
public data class Route(
    public val id: Long,
    public val kind: RouteKind,
    public val socketFactory: SocketFactory,
    public val resolve: (String) -> List<InetAddress>,
)
