package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Who is signed in: the answer says, among other things, whether the user is an administrator (`is_admin`). */
@Serializable
@SerialName("auth/current_user")
internal data class CurrentUserMessage(val id: Int) : ClientMessage
