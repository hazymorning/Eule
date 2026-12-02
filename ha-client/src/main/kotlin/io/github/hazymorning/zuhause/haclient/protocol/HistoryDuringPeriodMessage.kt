package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * The states of [entityIds] from [startTime] until now. With [minimalResponse] only the first state carries its
 * attributes; [noAttributes] leaves them out of every state but a thermostat's, which the recorder keeps whole.
 */
@Serializable
@SerialName("history/history_during_period")
internal data class HistoryDuringPeriodMessage(
    val id: Int,
    @SerialName("start_time") val startTime: String,
    @SerialName("entity_ids") val entityIds: List<String>,
    @SerialName("minimal_response") val minimalResponse: Boolean,
    @SerialName("no_attributes") val noAttributes: Boolean,
) : ClientMessage
