package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("config/floor_registry/list")
internal data class FloorRegistryListMessage(val id: Int) : ClientMessage
