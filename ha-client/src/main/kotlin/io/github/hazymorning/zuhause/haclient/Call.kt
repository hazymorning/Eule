package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.json.JsonObject

/** One `call_service` a command needs. [key] is unique for the life of the client. */
internal data class Call(
    val key: Long,
    val domain: String,
    val service: String,
    val data: JsonObject,
    val targets: List<ControlId>,
    val command: Command,
)
