package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

@Serializable
internal data class RemovedAttributesJson(val a: List<String> = emptyList())
