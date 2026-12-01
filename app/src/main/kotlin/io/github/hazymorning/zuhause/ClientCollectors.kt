package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch
import kotlin.time.Duration

/**
 * The collectors of the client's outputs (architecture decision 5.3.3), each handing what it sees to [reduce]. The
 * sign-in's own collector is not among them: it starts only once the client has the stored sign-in.
 */
fun CoroutineScope.collectClient(client: HomeAssistantClient, reduce: (transform: (AppState) -> AppState) -> Unit) {
    launch { client.home.collect { home -> reduce { it.withHome(home) } } }
    launch {
        client.connection.collect { connection ->
            reduce { it.withConnection(connection, System.currentTimeMillis()) }
        }
    }
    launch { client.activeAddress.collect { address -> reduce { it.copy(activeAddress = address) } } }
    launch { client.homeOnlyAway.collect { away -> reduce { it.copy(homeOnlyAway = away) } } }
    launch {
        client.connection.held(Timing.noticeDelay) { it != Connection.Connected }.collect { shown ->
            reduce { it.copy(isNoticeShown = shown) }
        }
    }
    launch {
        client.connection.held(Timing.unreachableAfter) { it == Connection.Reconnecting }.collect { unreachable ->
            reduce { it.copy(isUnreachable = unreachable) }
        }
    }
}

// True once [condition] has held for [duration], false at once when it stops.
@OptIn(ExperimentalCoroutinesApi::class)
private fun <T> Flow<T>.held(duration: Duration, condition: (T) -> Boolean): Flow<Boolean> =
    map(condition).distinctUntilChanged().transformLatest { holds ->
        if (holds) delay(duration)
        emit(holds)
    }
