package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@Suppress("UseDataClass") // Not a data class, so the access token and refresh token never appear in a string.
internal class TokenJson(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String? = null,
    @SerialName("expires_in") val expiresIn: Long,
    @SerialName("ha_auth_provider") val haAuthProvider: String? = null,
)
