package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/**
 * The user's Home Assistant. [id] is null until the server has been seen announcing; [externalAddresses]
 * lists the configured external address first, then the cloud address.
 */
@Serializable
public data class Server(
    public val id: ServerId?,
    public val homeName: String,
    public val internalAddress: Address?,
    public val externalAddresses: List<Address>,
)
