package io.github.hazymorning.zuhause.haclient.protocol

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonObject

/** One state of `history/history_during_period` in compressed form: [s] since [lu], in epoch seconds. */
@Serializable
internal data class HistoryStateJson(val s: String, val lu: Double, val a: JsonObject? = null)
