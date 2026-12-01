package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class CompressedStateJson(
    val s: String,
    val a: JsonObject = JsonObject(emptyMap()),
    val c: JsonElement = JsonNull,
)
