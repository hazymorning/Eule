package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("config/area_registry/list")
internal data class AreaRegistryListMessage(val id: Int) : ClientMessage
