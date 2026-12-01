package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.Serializable

@Serializable
data class RoomKey(val roomId: RoomId) : NavKey
