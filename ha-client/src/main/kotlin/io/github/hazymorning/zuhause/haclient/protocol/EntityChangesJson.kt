package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable

/** An event of `subscribe_entities`: states added, changed and removed. */
@Serializable
internal data class EntityChangesJson(
    val a: Map<String, CompressedStateJson> = emptyMap(),
    val c: Map<String, StateDiffJson> = emptyMap(),
    val r: List<String> = emptyList(),
)
