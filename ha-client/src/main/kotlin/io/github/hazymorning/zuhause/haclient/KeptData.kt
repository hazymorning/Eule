package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import io.github.hazymorning.zuhause.haclient.protocol.KeptValueJson
import io.github.hazymorning.zuhause.haclient.protocol.SetSystemDataMessage
import io.github.hazymorning.zuhause.haclient.protocol.SetUserDataMessage
import io.github.hazymorning.zuhause.haclient.protocol.SubscribeSystemDataMessage
import io.github.hazymorning.zuhause.haclient.protocol.SubscribeUserDataMessage
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEmpty
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.decodeFromJsonElement

/**
 * What Home Assistant keeps under [key] for every user of the home, as its frontend keeps what everyone shares, while
 * collected: sent on each socket that comes to serve and on each change; null while nothing is kept under it, or where
 * the server keeps nothing of the kind, as an older one does. Anyone may read it; only an administrator may change it
 * ([setSystemData]).
 */
public fun HomeAssistantClient.systemData(key: String): Flow<JsonElement?> =
    kept { SubscribeSystemDataMessage(it, key) }

/** Keeps [value] under [key] for every user of the home; only an administrator may. True once the server has it. */
public suspend fun HomeAssistantClient.setSystemData(key: String, value: JsonElement): Boolean =
    loop.tell { SetSystemDataMessage(it, key, value) }

/**
 * What Home Assistant keeps under [key] for the user signed in alone, as its frontend keeps a user's own choices for
 * every device they sign in on, while collected, as [systemData] comes. Every user reads and changes their own
 * ([setUserData]).
 */
public fun HomeAssistantClient.userData(key: String): Flow<JsonElement?> = kept { SubscribeUserDataMessage(it, key) }

/** Keeps [value] under [key] for the user signed in alone. True once the server has it. */
public suspend fun HomeAssistantClient.setUserData(key: String, value: JsonElement): Boolean =
    loop.tell { SetUserDataMessage(it, key, value) }

// What the subscription [build] makes tells is kept, on each socket that comes to serve. A server that refuses it
// keeps nothing of the kind, which counts as nothing kept, so that no one waits for it; a socket that closes first
// tells nothing, and the next one does.
private fun HomeAssistantClient.kept(build: (Int) -> ClientMessage): Flow<JsonElement?> =
    loop.following { pass ->
        pass
            .events(build)
            .map<JsonElement, JsonElement?> { protocolJson.decodeFromJsonElement<KeptValueJson>(it).value }
            .onEmpty { emit(null) }
    }
