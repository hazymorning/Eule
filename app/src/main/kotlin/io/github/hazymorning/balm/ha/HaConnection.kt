package io.github.hazymorning.balm.ha

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

sealed interface ConnectionStatus {
    /** Not started, or no server set up. */
    data object Idle : ConnectionStatus
    data object Connecting : ConnectionStatus
    data class Connected(val baseUrl: HttpUrl, val version: String) : ConnectionStatus
    /** No connection right now; the next attempt starts at [retryAt] (epoch milliseconds). */
    data class Offline(val retryAt: Long, val cause: String) : ConnectionStatus
    /** The server no longer accepts the login. */
    data object LoginRequired : ConnectionStatus
}

/** The addresses under which the server may be reachable, most preferred first. */
fun interface Endpoints {
    suspend fun candidates(): List<HttpUrl>
}

fun interface Credentials {
    /** A valid access token; a fresh one when [refresh]. Throws [AuthRejectedException] when only a login helps. */
    suspend fun accessToken(base: HttpUrl, refresh: Boolean): String

    /** [base] refused the access token: it may not be this server at all. */
    fun refused(base: HttpUrl) {}
}

class HaError(val code: String, message: String, val translationKey: String? = null) : Exception(message)

class NotConnectedException : IOException("not connected")

/**
 * The WebSocket connection to Home Assistant. Once started it stays connected: it tries every address of the
 * server, refreshes the access token, follows the entities it is told to and reconnects after any loss.
 */
class HaConnection(
    private val http: OkHttpClient,
    private val scope: CoroutineScope,
    private val endpoints: Endpoints,
    private val credentials: Credentials,
    private val entities: EntityStore,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    private val mutableStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Idle)
    val status: StateFlow<ConnectionStatus> = mutableStatus.asStateFlow()

    /** Null until someone said what to follow; following nothing would drop the last known states. */
    private val followed = MutableStateFlow<Set<String>?>(null)
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val session = MutableStateFlow<Session?>(null)
    private var loop: Job? = null

    fun start() {
        if (loop?.isActive == true) return
        loop = scope.launch { run() }
    }

    fun stop() {
        loop?.cancel()
        loop = null
        session.value?.close()
        entities.offline()
        mutableStatus.value = ConnectionStatus.Idle
    }

    /** Cuts a pending wait short, after the network came back or someone asked to retry. */
    fun retryNow() {
        if (status.value is ConnectionStatus.LoginRequired) start()
        wake.trySend(Unit)
    }

    /** Drops the current connection and connects again, after the network changed under it. */
    fun reconnect() {
        session.value?.close()
        wake.trySend(Unit)
    }

    fun follow(ids: Set<String>) {
        followed.value = ids
    }

    /**
     * Runs an action; waits a moment for a connection that is being set up. Actions such as scripts may run for
     * minutes, so only a lost connection ends the wait for the answer. [returnResponse] asks for the data the action
     * returns; when Home Assistant says the action works the other way, it is asked once more that way.
     */
    suspend fun callService(
        domain: String,
        service: String,
        data: JsonObject,
        target: JsonObject?,
        returnResponse: Boolean = false,
    ): JsonElement? = try {
        callServiceOnce(domain, service, data, target, returnResponse)
    } catch (e: HaError) {
        when (e.translationKey) {
            "service_lacks_response_request" -> callServiceOnce(domain, service, data, target, true)
            "service_does_not_support_response" -> callServiceOnce(domain, service, data, target, false)
            else -> throw e
        }
    }

    private suspend fun callServiceOnce(
        domain: String,
        service: String,
        data: JsonObject,
        target: JsonObject?,
        returnResponse: Boolean,
    ): JsonElement? = request(
        buildJsonObject {
            put("type", "call_service")
            put("domain", domain)
            put("service", service)
            put("service_data", data)
            if (target != null) put("target", target)
            if (returnResponse) put("return_response", true)
        },
        timeout = null,
    )

    suspend fun request(command: JsonObject, timeout: Long? = REQUEST_TIMEOUT): JsonElement? {
        val live = withTimeoutOrNull(CONNECT_WAIT) { session.first { it != null } } ?: throw NotConnectedException()
        return live.request(command, timeout)
    }

    private suspend fun run() {
        var failures = 0
        var refreshToken = false
        while (true) {
            mutableStatus.value = ConnectionStatus.Connecting
            val end = try {
                connect(refreshToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRejectedException) {
                End.Rejected
            } catch (e: Exception) {
                End.Failed(e.message ?: e.javaClass.simpleName)
            }
            entities.offline()
            when (end) {
                End.Rejected -> {
                    mutableStatus.value = ConnectionStatus.LoginRequired
                    return
                }
                End.TokenRefused -> {
                    if (refreshToken) {
                        mutableStatus.value = ConnectionStatus.LoginRequired
                        return
                    }
                    refreshToken = true
                    continue
                }
                is End.Closed -> {
                    refreshToken = false
                    failures = if (end.afterConnecting) 0 else failures + 1
                    val wait = if (end.afterConnecting) RECONNECT_PAUSE else backoff(failures)
                    mutableStatus.value = ConnectionStatus.Offline(clock() + wait, end.cause)
                    pause(wait)
                }
                is End.Failed -> {
                    failures += 1
                    val wait = backoff(failures)
                    mutableStatus.value = ConnectionStatus.Offline(clock() + wait, end.cause)
                    pause(wait)
                }
            }
        }
    }

    private suspend fun pause(millis: Long) {
        while (wake.tryReceive().isSuccess) {
            // Wake-ups from before this pause are stale.
        }
        if (millis > 0) withTimeoutOrNull(millis) { wake.receive() }
    }

    private suspend fun connect(refreshToken: Boolean): End = coroutineScope {
        val candidates = endpoints.candidates()
        if (candidates.isEmpty()) return@coroutineScope End.Failed("no address")
        val opened = open(candidates)
        val live = Session(opened.socket)
        try {
            val hello = withTimeout(HANDSHAKE_TIMEOUT) { opened.messages.receive() }
            if (hello.type != "auth_required") return@coroutineScope End.Failed("unexpected ${hello.type}")
            val token = credentials.accessToken(opened.base, refreshToken)
            opened.socket.send(buildJsonObject { put("type", "auth"); put("access_token", token) }.toString())
            val answer = withTimeout(HANDSHAKE_TIMEOUT) { opened.messages.receive() }
            if (answer.type == "auth_invalid") {
                credentials.refused(opened.base)
                return@coroutineScope End.TokenRefused
            }
            if (answer.type != "auth_ok") return@coroutineScope End.Failed("unexpected ${answer.type}")

            live.send(buildJsonObject {
                put("type", "supported_features")
                put("features", buildJsonObject { put("coalesce_messages", 1) })
            })
            session.value = live
            mutableStatus.value = ConnectionStatus.Connected(opened.base, answer.string("ha_version").orEmpty())
            val following = launch {
                // Right after a start Home Assistant takes connections before its integrations added their entities.
                val running = running(live)
                entities.settle(running)
                if (!running) {
                    launch {
                        do { delay(STARTUP_CHECK) } while (!running(live))
                        entities.settle(true)
                    }
                }
                followed.collect { ids -> if (ids != null) live.follow(ids) }
            }
            for (message in opened.messages) live.dispatch(message)
            following.cancel()
            End.Closed(afterConnecting = true, cause = opened.closeCause ?: "closed")
        } catch (e: kotlinx.coroutines.TimeoutCancellationException) {
            End.Failed("timeout")
        } finally {
            session.value = null
            live.close()
    /** Whether Home Assistant has started; one that cannot say counts as running. */
    private suspend fun running(live: Session): Boolean = try {
        val config = live.request(buildJsonObject { put("type", "get_config") }, REQUEST_TIMEOUT) as? JsonObject
        config?.string("state").let { it == null || it == "RUNNING" }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        true
    }

        }
    }

    /** Opens a socket to the first address that answers; later addresses start a little later. */
    private suspend fun open(candidates: List<HttpUrl>): Opened = coroutineScope {
        val winner = CompletableDeferred<Opened>()
        val failures = AtomicInteger(0)
        val attempts = candidates.mapIndexed { index, base ->
            launch {
                delay(index * HEAD_START)
                try {
                    val opened = openSocket(base)
                    if (!winner.complete(opened)) opened.socket.cancel()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (failures.incrementAndGet() == candidates.size) winner.completeExceptionally(e)
                }
            }
        }
        try {
            winner.await()
        } finally {
            attempts.forEach { it.cancel() }
        }
    }

    private suspend fun openSocket(base: HttpUrl): Opened {
        val opened = CompletableDeferred<Unit>()
        val connection = Opened(base)
        val request = Request.Builder().url(base.newBuilder().encodedPath("/api/websocket").build()).build()
        connection.socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                opened.complete(Unit)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                when (val parsed = runCatching { HaJson.parseToJsonElement(text) }.getOrNull()) {
                    is JsonArray -> parsed.forEach { (it as? JsonObject)?.let(connection.messages::trySend) }
                    is JsonObject -> connection.messages.trySend(parsed)
                    else -> Unit
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                connection.closeCause = "closed $code"
                connection.messages.close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                connection.messages.close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                connection.closeCause = t.message ?: t.javaClass.simpleName
                opened.completeExceptionally(t)
                connection.messages.close()
            }
        })
        try {
            opened.await()
        } catch (e: Throwable) {
            connection.socket.cancel()
            throw e
        }
        return connection
    }

    private class Opened(val base: HttpUrl) {
        val messages = Channel<JsonObject>(Channel.UNLIMITED)
        lateinit var socket: WebSocket
        @Volatile var closeCause: String? = null
    }

    private sealed interface End {
        data object Rejected : End
        data object TokenRefused : End
        data class Closed(val afterConnecting: Boolean, val cause: String) : End
        data class Failed(val cause: String) : End
    }

    /** One authenticated connection. */
    private inner class Session(private val socket: WebSocket) {
        private val sending = Any()
        private var lastId = 0
        private val pending = ConcurrentHashMap<Int, CompletableDeferred<JsonObject>>()
        private val subscriptions = ConcurrentHashMap<Int, Set<String>>()
        private var active: Int? = null
        private var activeIds: Set<String> = emptySet()
        private var requested: Set<String>? = null

        /**
         * Sends [command] under the next ID. Home Assistant refuses an ID lower than one it already saw, so taking
         * the ID and sending are one step; [register] runs in it, before an answer can arrive.
         */
        fun send(command: JsonObject, register: (Int) -> Unit = {}): Int = synchronized(sending) {
            val id = ++lastId
            register(id)
            if (!socket.send(JsonObject(command + ("id" to JsonPrimitive(id))).toString())) throw NotConnectedException()
            id
        }

        suspend fun request(command: JsonObject, timeout: Long?): JsonElement? {
            val answer = CompletableDeferred<JsonObject>()
            var id = 0
            try {
                send(command) {
                    id = it
                    pending[it] = answer
                }
                val result = if (timeout == null) {
                    answer.await()
                } else {
                    withTimeoutOrNull(timeout) { answer.await() } ?: throw IOException("timeout")
                }
                if (result.type == "pong") return null
                if (result["success"] != JsonPrimitive(true)) {
                    val error = result["error"] as? JsonObject
                    throw HaError(
                        error?.string("code") ?: "unknown",
                        error?.string("message") ?: "failed",
                        error?.string("translation_key"),
                    )
                }
                return result["result"]
            } finally {
                pending.remove(id)
            }
        }

        /**
         * Follows exactly [entityIds]: a new subscription takes over once its first message arrived. Runs apart from
         * [dispatch], whose thread would otherwise meet that first message before the subscription is known.
         */
        @Synchronized
        fun follow(entityIds: Set<String>) {
            // One ID that Home Assistant refuses would cost the whole subscription.
            val wanted = entityIds.filterTo(HashSet()) { EntityIdPattern.matches(it) }
            if (wanted == requested) return
            requested = wanted
            if (wanted.isEmpty()) {
                // An empty list would subscribe to every entity.
                (listOfNotNull(active) + subscriptions.keys).forEach(::unsubscribe)
                subscriptions.clear()
                active = null
                activeIds = emptySet()
                entities.replace(emptySet(), JsonObject(emptyMap()))
                return
            }
            val id = send(buildJsonObject {
                put("type", "subscribe_entities")
                put("entity_ids", buildJsonArray { wanted.sorted().forEach { add(JsonPrimitive(it)) } })
            })
            subscriptions[id] = wanted
        }

        @Synchronized
        fun dispatch(message: JsonObject) {
            val id = message["id"]?.let { (it as? JsonPrimitive)?.intOrNull } ?: return
            when (message.type) {
                "result", "pong" -> {
                    pending[id]?.complete(message)
                    if (message.type == "result" && message["success"] != JsonPrimitive(true) &&
                        subscriptions.remove(id) != null
                    ) {
                        requested = if (active != null) activeIds else null
                    }
                }
                "event" -> onEvent(id, message["event"]?.jsonObject ?: return)
            }
        }

        private fun onEvent(id: Int, event: JsonObject) {
            if (id == active) {
                entities.apply(event)
                return
            }
            val wanted = subscriptions.remove(id) ?: return
            if ((active ?: 0) > id) {
                // A newer subscription already took over.
                unsubscribe(id)
                return
            }
            val previous = active
            active = id
            activeIds = wanted
            entities.replace(wanted, event)
            previous?.let(::unsubscribe)
        }

        private fun unsubscribe(subscription: Int) {
            try {
                send(buildJsonObject { put("type", "unsubscribe_events"); put("subscription", subscription) })
            } catch (e: NotConnectedException) {
                // A closed socket ends every subscription anyway.
            }
        }

        fun close() {
            socket.cancel()
            pending.values.forEach { it.completeExceptionally(NotConnectedException()) }
        }
    }

    private companion object {
        const val HEAD_START = 400L
        const val STARTUP_CHECK = 2_000L
        const val RECONNECT_PAUSE = 250L
        const val HANDSHAKE_TIMEOUT = 10_000L
        const val REQUEST_TIMEOUT = 15_000L
        const val CONNECT_WAIT = 5_000L
        val BACKOFF = longArrayOf(500, 1_000, 2_000, 4_000, 7_000, 10_000)

        fun backoff(failures: Int): Long = BACKOFF[(failures - 1).coerceIn(0, BACKOFF.lastIndex)]
    }
}

private val JsonObject.type: String? get() = string("type")

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
