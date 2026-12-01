package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
internal data class ContextJson(val id: String, @SerialName("parent_id") val parentId: String? = null)
