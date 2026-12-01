package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// Not a data class, so the access token never appears in a string.
@Serializable
@SerialName("auth")
internal class AuthMessage(@SerialName("access_token") val accessToken: String) : ClientMessage
