package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

/** The result of `usage_prediction/common_control`: the entities used most at this time of day. */
@Serializable
internal data class UsagePredictionJson(val entities: List<String> = emptyList())
