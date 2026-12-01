package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class StateDiffJson(
    @SerialName("+") val added: CompressedChangeJson? = null,
    @SerialName("-") val removed: RemovedAttributesJson? = null,
)
