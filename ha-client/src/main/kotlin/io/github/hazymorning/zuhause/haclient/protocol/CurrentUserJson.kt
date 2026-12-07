package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** The answer to `auth/current_user`. */
@Serializable
internal data class CurrentUserJson(
    val id: String,
    val name: String? = null,
    @SerialName("is_admin") val isAdmin: Boolean = false,
)
