package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
@SerialName("usage_prediction/common_control")
internal data class UsagePredictionCommonControlMessage(val id: Int, val limit: Int) : ClientMessage
