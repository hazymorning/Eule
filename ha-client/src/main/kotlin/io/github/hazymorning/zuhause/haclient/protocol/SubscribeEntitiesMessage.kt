package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("subscribe_entities")
internal data class SubscribeEntitiesMessage(val id: Int) : ClientMessage
