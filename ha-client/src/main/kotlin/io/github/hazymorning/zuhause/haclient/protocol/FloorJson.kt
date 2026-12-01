package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class FloorJson(@SerialName("floor_id") val floorId: String, val name: String, val level: Int? = null)
