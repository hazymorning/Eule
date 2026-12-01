package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

@Serializable
internal data class AuthInvalidMessage(val message: String = "") : ServerMessage
