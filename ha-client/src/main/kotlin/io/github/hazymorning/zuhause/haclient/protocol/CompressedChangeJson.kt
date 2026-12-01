package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject

@Serializable
internal data class CompressedChangeJson(val s: String? = null, val a: JsonObject? = null, val c: JsonElement? = null)
