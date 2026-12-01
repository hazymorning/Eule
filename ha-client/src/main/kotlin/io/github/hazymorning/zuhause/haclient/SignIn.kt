package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException

/** A sign-in: the server, the client id and the access and refresh tokens. Times are wall-clock epoch milliseconds. */
@Serializable
// Not a data class, so the tokens never appear in a string; S6 fixes what it holds.
@Suppress("UseDataClass", "LongParameterList")
public class SignIn internal constructor(
    public val server: Server,
    internal val clientId: String,
    internal val method: String?,
    internal val isLocalOnly: Boolean,
    internal val refreshToken: String,
    internal val accessToken: String,
    internal val accessTokenExpiresAt: Long,
    internal val lastUsedAt: Long,
    internal val version: Int = SIGN_IN_VERSION,
) {
    /** Home Assistant accepts it only from the home network: a local-only user or a trusted-networks sign-in. */
    public val isHomeOnly: Boolean get() = isLocalOnly || method == TRUSTED_NETWORKS

    public fun encode(): ByteArray = protocolJson.encodeToString(serializer(), this).toByteArray(Charsets.UTF_8)

    internal fun copy(
        server: Server = this.server,
        isLocalOnly: Boolean = this.isLocalOnly,
        accessToken: String = this.accessToken,
        accessTokenExpiresAt: Long = this.accessTokenExpiresAt,
        lastUsedAt: Long = this.lastUsedAt,
    ): SignIn =
        SignIn(
            server = server,
            clientId = clientId,
            method = method,
            isLocalOnly = isLocalOnly,
            refreshToken = refreshToken,
            accessToken = accessToken,
            accessTokenExpiresAt = accessTokenExpiresAt,
            lastUsedAt = lastUsedAt,
        )

    public companion object {
        /** The sign-in [encode] wrote; null when the bytes are not one this version can read. */
        public fun decode(bytes: ByteArray): SignIn? =
            try {
                protocolJson.decodeFromString(serializer(), bytes.toString(Charsets.UTF_8)).takeIf {
                    it.version == SIGN_IN_VERSION
                }
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}

private const val SIGN_IN_VERSION = 1
private const val TRUSTED_NETWORKS = "trusted_networks"
