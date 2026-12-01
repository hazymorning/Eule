package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.haclient.Server
import kotlinx.serialization.Serializable

/** Connect; [server] is set only when Home Assistant ended the sign-in, so Connect opens on it. */
@Serializable
data class ConnectKey(val server: Server? = null) : NavKey
