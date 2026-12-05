package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

/** A state in the compressed form of `subscribe_entities`; [lc] is when the state last changed, in epoch seconds. */
@Serializable
internal data class CompressedStateJson(
    val s: String,
    val a: JsonObject = JsonObject(emptyMap()),
    val c: JsonElement = JsonNull,
    val lc: Double? = null,
)
