package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("auth_invalid")
internal data class AuthInvalidMessage(val message: String) : ServerMessage
