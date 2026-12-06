package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.scan
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * The collectors of the client's outputs (architecture decision 5.3.3), each handing what it sees to [reduce]; whether
 * the app is started ([isStarted]) tells when a visit begins. The sign-in's own collector is not among them: it starts
 * only once the client has the stored sign-in.
 */
fun CoroutineScope.collectClient(
    client: HomeAssistantClient,
    isStarted: Flow<Boolean>,
    reduce: (transform: (AppState) -> AppState) -> Unit,
) {
    launch { client.home.collect { home -> reduce { it.withHome(home) } } }
    launch {
        client.connection.collect { connection ->
            reduce { it.withConnection(connection, System.currentTimeMillis()) }
        }
    }
    launch { client.activeAddress.collect { address -> reduce { it.copy(activeAddress = address) } } }
    launch { client.homeOnlyAway.collect { away -> reduce { it.copy(homeOnlyAway = away) } } }
    launch { noticeShown(client.connection, isStarted).collect { shown -> reduce { it.copy(isNoticeShown = shown) } } }
    launch {
        client.connection.held(Timing.unreachableAfter) { it == Connection.Reconnecting }.collect { unreachable ->
            reduce { it.copy(isUnreachable = unreachable) }
        }
    }
}

// Whether the connection note shows: once the link has been down for the notice delay, and while it first comes up in
// a visit, which begins each time the app is started, once that has taken the longer link grace.
@OptIn(ExperimentalCoroutinesApi::class)
private fun noticeShown(connection: Flow<Connection>, isStarted: Flow<Boolean>): Flow<Boolean> =
    isStarted
        .filter { it }
        .flatMapLatest { connection.scan(Link(wait = null, hasBeenUp = false), Link::next).drop(1) }
        .map { it.wait }
        .distinctUntilChanged()
        .transformLatest { wait ->
            if (wait != null) delay(wait)
            emit(wait != null)
        }

// How long the note waits on the link as it is, null while it is up, and whether it has been up in this visit.
private data class Link(val wait: Duration?, val hasBeenUp: Boolean) {
    fun next(connection: Connection): Link =
        when {
            connection == Connection.Connected -> Link(wait = null, hasBeenUp = true)
            connection == Connection.Reconnecting && !hasBeenUp -> copy(wait = Timing.linkGrace)
            else -> copy(wait = Timing.noticeDelay)
        }
}

// True once [condition] has held for [duration], false at once when it stops.
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T> Flow<T>.held(duration: Duration, condition: (T) -> Boolean): Flow<Boolean> =
    map(condition).distinctUntilChanged().transformLatest { holds ->
        if (holds) delay(duration)
        emit(holds)
    }
