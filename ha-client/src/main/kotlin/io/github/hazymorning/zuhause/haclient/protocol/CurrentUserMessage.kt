package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Who is signed in ([CurrentUserJson]). */
@Serializable
@SerialName("auth/current_user")
internal data class CurrentUserMessage(val id: Int) : ClientMessage
