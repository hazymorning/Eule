package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.SetSystemDataMessage
import io.github.hazymorning.zuhause.haclient.protocol.SubscribeSystemDataMessage
import io.github.hazymorning.zuhause.haclient.protocol.SystemDataJson
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * What Home Assistant keeps under [key] for every user of the home, as its frontend keeps what everyone shares, while
 * collected: sent on each socket that comes to serve and on each change; null while nothing is kept under it. Anyone
 * may read it; only an administrator may change it ([setSystemData]).
 */
public fun HomeAssistantClient.systemData(key: String): Flow<JsonElement?> =
    loop
        .subscription { SubscribeSystemDataMessage(it, key) }
        .map { protocolJson.decodeFromJsonElement<SystemDataJson>(it).value }

/** Keeps [value] under [key] for every user of the home; only an administrator may. True once the server has it. */
public suspend fun HomeAssistantClient.setSystemData(key: String, value: JsonElement): Boolean =
    loop.tell { SetSystemDataMessage(it, key, value) }
