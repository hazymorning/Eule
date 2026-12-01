package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("config/entity_registry/list")
internal data class EntityRegistryListMessage(val id: Int) : ClientMessage
