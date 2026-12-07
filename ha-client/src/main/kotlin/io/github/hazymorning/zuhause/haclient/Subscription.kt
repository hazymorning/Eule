package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.serialization.json.JsonElement

/**
 * The events of the subscription [build] makes, while collected: it is made on each socket that comes to serve and
 * ended on the server once collection stops. Each collection makes one of its own.
 */
internal fun ConnectionLoop.subscription(build: (Int) -> ClientMessage): Flow<JsonElement> =
    following { pass -> pass.events(build) }

/** What [follow] makes of each pass that comes to serve, on the pass's lane, while collected. */
@OptIn(ExperimentalCoroutinesApi::class) // flatMapLatest
internal fun <T> ConnectionLoop.following(follow: (ConnectionPass) -> Flow<T>): Flow<T> =
    serving.flatMapLatest { pass -> pass?.let(follow) ?: emptyFlow() }.flowOn(serial)
