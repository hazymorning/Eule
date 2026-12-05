package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

/** What a change adds in compressed form; [lc] comes with a change of the state, when it changed. */
@Serializable
internal data class CompressedChangeJson(
    val s: String? = null,
    val a: JsonObject? = null,
    val c: JsonElement? = null,
    val lc: Double? = null,
)
