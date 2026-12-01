package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.builtins.ListSerializer

/** A sign-out's revoke that has not reached the server yet. */
@Serializable
// Not a data class, so the refresh token never appears in a string; what it holds is fixed by sign-out.
@Suppress("UseDataClass", "LongParameterList")
public class Revocation internal constructor(
    internal val refreshToken: String,
    internal val clientId: String,
    internal val internalAddress: Address?,
    internal val externalAddresses: List<Address>,
    internal val lastUsedAt: Long,
    /** The server's id, so that its home address is proven by its announcement before the token goes there. */
    internal val serverId: ServerId? = null,
    internal val isHomeOnly: Boolean = false,
) {
    internal val server: Server
        get() =
            Server(
                id = serverId,
                homeName = "",
                internalAddress = internalAddress,
                externalAddresses = externalAddresses,
            )

    public companion object {
        public fun encode(revocations: List<Revocation>): ByteArray =
            protocolJson.encodeToString(ListSerializer(serializer()), revocations).toByteArray(Charsets.UTF_8)

        /** The revocations [encode] wrote; null when the bytes cannot be read. */
        public fun decode(bytes: ByteArray): List<Revocation>? =
            try {
                protocolJson.decodeFromString(ListSerializer(serializer()), bytes.toString(Charsets.UTF_8))
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}
