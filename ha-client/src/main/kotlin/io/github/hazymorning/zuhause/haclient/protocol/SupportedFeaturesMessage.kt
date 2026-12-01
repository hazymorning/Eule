package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("supported_features")
internal data class SupportedFeaturesMessage(val id: Int, val features: FeaturesJson) : ClientMessage
