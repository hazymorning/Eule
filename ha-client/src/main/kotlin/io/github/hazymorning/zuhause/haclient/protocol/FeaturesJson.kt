package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class FeaturesJson(@SerialName("coalesce_messages") val coalesceMessages: Int)
