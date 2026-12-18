package io.github.hazymorning.malu.ha

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.channels.ReceiveChannel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.job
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
import kotlinx.serialization.json.put
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.io.IOException
import java.security.cert.X509Certificate
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

sealed interface ConnectionStatus {
    data object Idle : ConnectionStatus
    data object Connecting : ConnectionStatus
    data class Connected(val baseUrl: HttpUrl) : ConnectionStatus
    data object Offline : ConnectionStatus
    data object LoginRequired : ConnectionStatus

    /** The server at [host] and [port] shows [certificate] instead of the one the user trusted there. */
    data class CertificateChanged(val host: String, val port: Int, val certificate: X509Certificate) : ConnectionStatus
}

fun interface Endpoints {
    fun candidates(): List<HttpUrl>
}

fun interface Credentials {
    suspend fun accessToken(base: HttpUrl, refresh: Boolean): String

    fun refused(base: HttpUrl) {}
}

class HaError(val code: String, message: String, val translationKey: String? = null) : Exception(message)

class NotConnectedException : IOException("not connected")

class HaConnection(
    client: Lazy<OkHttpClient>,
    private val scope: CoroutineScope,
    private val endpoints: Endpoints,
    private val credentials: Credentials,
    private val entities: EntityStore,
) {
    private val http by client
    private val mutableStatus = MutableStateFlow<ConnectionStatus>(ConnectionStatus.Idle)
    val status: StateFlow<ConnectionStatus> = mutableStatus.asStateFlow()

    private val followed = MutableStateFlow<Set<String>?>(null)
    private val wake = Channel<Unit>(Channel.CONFLATED)
    private val session = MutableStateFlow<Session?>(null)
    private var loop: Job? = null

    @Synchronized
    fun start() {
        val previous = loop
        if (previous?.isActive == true) return
        loop = scope.launch {
            previous?.join()
            run()
        }
    }

    @Synchronized
    fun stop() {
        loop?.cancel()
        mutableStatus.value = ConnectionStatus.Idle
    }

    /**
     * Tries again now, also after a refused login or a changed certificate. [closeSession] first ends a session that
     * may lead the wrong way.
     */
    fun retry(closeSession: Boolean = false) {
        if (closeSession) session.value?.close()
        wake.trySend(Unit)
    }

    fun follow(ids: Set<String>) {
        followed.value = ids
    }

    /**
     * Runs an action. Scripts may run for minutes, so only a lost connection ends the wait for the answer. When Home
     * Assistant says the action handles [returnResponse] the other way, it is asked once more that way.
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

    /** Sets the status unless this loop was stopped, so that a stopped loop cannot speak for the next one. */
    private suspend fun report(status: ConnectionStatus) {
        val job = currentCoroutineContext().job
        synchronized(this) { if (job.isActive) mutableStatus.value = status }
    }

    private suspend fun run() {
        var failures = 0
        var refreshToken = false
        while (true) {
            report(ConnectionStatus.Connecting)
            val end = try {
                connect(refreshToken)
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRejectedException) {
                End.Waits(ConnectionStatus.LoginRequired)
            } catch (e: CertificateChangedException) {
                End.Waits(ConnectionStatus.CertificateChanged(e.host, e.port, e.certificate))
            } catch (e: Exception) {
                End.Failed
            }
            if (end == End.TokenRefused) {
                refreshToken = true
                continue
            }
            refreshToken = false
            // A wake while connecting asked for this attempt; only one after its outcome is shown asks for the next.
            wake.tryReceive()
            if (end is End.Waits) {
                failures = 0
                report(end.status)
                wake.receive()
            } else {
                failures = if (end == End.Closed) 0 else failures + 1
                report(ConnectionStatus.Offline)
                withTimeoutOrNull(if (failures == 0) RECONNECT_PAUSE else backoff(failures)) { wake.receive() }
            }
        }
    }

    private suspend fun connect(refreshToken: Boolean): End = coroutineScope {
        val candidates = endpoints.candidates()
        if (candidates.isEmpty()) return@coroutineScope End.Failed
        val opened = open(candidates)
        val live = Session(opened.socket, entities)
        try {
            val hello = withTimeout(HANDSHAKE_TIMEOUT) { opened.messages.receive() }.singleOrNull()
            if (hello?.type != "auth_required") return@coroutineScope End.Failed
            // The phone may have left the network that allowed http while the socket opened.
            if (!opened.base.isHttps && opened.base !in endpoints.candidates()) return@coroutineScope End.Failed
            val token = credentials.accessToken(opened.base, refreshToken)
            opened.socket.send(buildJsonObject { put("type", "auth"); put("access_token", token) }.toString())
            val answer = withTimeout(HANDSHAKE_TIMEOUT) { opened.messages.receive() }.singleOrNull()
            if (answer?.type == "auth_invalid") {
                credentials.refused(opened.base)
                // A refused token is renewed once; refused again, it takes a new login.
                return@coroutineScope if (refreshToken) End.Waits(ConnectionStatus.LoginRequired) else End.TokenRefused
            }
            if (answer?.type != "auth_ok") return@coroutineScope End.Failed

            live.send(buildJsonObject {
                put("type", "supported_features")
                put("features", buildJsonObject { put("coalesce_messages", 1) })
            })
            session.value = live
            report(ConnectionStatus.Connected(opened.base))
            val since = TimeSource.Monotonic.markNow()
            val following = launch {
                // Right after a start, Home Assistant accepts connections before its integrations add their entities.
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
            for (frame in opened.messages) live.dispatch(frame)
            following.cancel()
            // Only a session that lasted counts as one; a server that drops each socket at once is waited for longer.
            if (since.elapsedNow() >= STEADY) End.Closed else End.Failed
        } catch (e: TimeoutCancellationException) {
            End.Failed
        } finally {
            session.value = null
            live.close()
            entities.offline()
        }
    }

    private suspend fun running(live: Session): Boolean = try {
        val config = live.request(buildJsonObject { put("type", "get_config") }, REQUEST_TIMEOUT) as? JsonObject
        config?.string("state").let { it == null || it == "RUNNING" }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        // A server that does not say it is starting counts as running, so that the IDs it lacks show as missing.
        true
    }

    private suspend fun open(candidates: List<HttpUrl>): Opened = coroutineScope {
        val winner = CompletableDeferred<Opened>()
        val failures = AtomicInteger(0)
        val changed = AtomicReference<CertificateChangedException>()
        val attempts = candidates.mapIndexed { index, base ->
            launch {
                delay(index * HEAD_START)
                try {
                    val opened = openSocket(base)
                    if (!winner.complete(opened)) opened.socket.cancel()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    e.certificateChange()?.let(changed::set)
                    // Of all failures, a changed certificate is the one the user can mend, so it is the one told.
                    if (failures.incrementAndGet() == candidates.size) winner.completeExceptionally(changed.get() ?: e)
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
        val messages = Channel<List<JsonObject>>(Channel.UNLIMITED)
        val request = Request.Builder().url(base.newBuilder().encodedPath("/api/websocket").build()).build()
        val socket = http.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                opened.complete(Unit)
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                // With coalescing on, Home Assistant sends several messages as one array.
                when (val parsed = runCatching { HaJson.parseToJsonElement(text) }.getOrNull()) {
                    is JsonArray -> messages.trySend(parsed.filterIsInstance<JsonObject>())
                    is JsonObject -> messages.trySend(listOf(parsed))
                    else -> Unit
                }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                webSocket.close(1000, null)
                messages.close()
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                messages.close()
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                opened.completeExceptionally(t)
                messages.close()
            }
        })
        try {
            opened.await()
        } catch (e: Throwable) {
            socket.cancel()
            throw e
        }
        return Opened(base, socket, messages)
    }

    private class Opened(val base: HttpUrl, val socket: WebSocket, val messages: ReceiveChannel<List<JsonObject>>)

    private sealed interface End {
        data object TokenRefused : End
        data object Closed : End
        data object Failed : End

        /** Only the user can mend what [status] tells, so the next attempt waits for them. */
        class Waits(val status: ConnectionStatus) : End
    }

    /** One logged-in socket: its requests, and the subscriptions that follow entities into [entities]. */
    private class Session(private val socket: WebSocket, private val entities: EntityStore) {
        private var lastId = 0
        private val pending = ConcurrentHashMap<Int, CompletableDeferred<JsonObject>>()
        private val subscribed = HashSet<String>()
        private val announcing = HashMap<Int, Set<String>>()
        private var announced = false
        private var closed = false

        /** Sends [command] under the next ID; Home Assistant refuses an ID lower than one it already saw. */
        @Synchronized
        fun send(command: JsonObject, register: (Int) -> Unit = {}): Int {
            val id = ++lastId
            register(id)
            if (!socket.send(JsonObject(command + ("id" to JsonPrimitive(id))).toString())) throw NotConnectedException()
            return id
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

        /** Subscribes the IDs not followed yet; those no longer wanted stay until the next session. */
        @Synchronized
        fun follow(ids: Set<String>) {
            if (closed) return
            val adding = ids.filterTo(HashSet()) { EntityIdPattern.matches(it) && it !in subscribed }
            if (adding.isEmpty()) {
                // An empty list would subscribe to every entity; following none is known at once.
                if (subscribed.isEmpty() && !announced) announce(emptySet(), JsonObject(emptyMap()))
                return
            }
            subscribed += adding
            val id = send(buildJsonObject {
                put("type", "subscribe_entities")
                put("entity_ids", buildJsonArray { adding.sorted().forEach { add(JsonPrimitive(it)) } })
            })
            announcing[id] = adding
        }

        /** Takes one frame of messages, and all its changes to entities at once. */
        @Synchronized
        fun dispatch(frame: List<JsonObject>) {
            val changes = ArrayList<JsonObject>()
            for (message in frame) {
                val id = (message["id"] as? JsonPrimitive)?.intOrNull ?: continue
                if (message.type == "result") {
                    pending[id]?.complete(message)
                    // The next follow asks again for the IDs of a refused subscription.
                    if (message["success"] != JsonPrimitive(true)) announcing.remove(id)?.let { subscribed -= it }
                    continue
                }
                val event = (message["event"] as? JsonObject)?.takeIf { message.type == "event" } ?: continue
                val ids = announcing.remove(id)
                if (ids == null) {
                    changes += event
                } else {
                    entities.apply(changes)
                    changes.clear()
                    announce(ids, event)
                }
            }
            entities.apply(changes)
        }

        private fun announce(ids: Set<String>, event: JsonObject) {
            entities.announce(ids, event, if (announced) null else subscribed.toSet())
            announced = true
        }

        @Synchronized
        fun close() {
            closed = true
            socket.cancel()
            pending.values.forEach { it.completeExceptionally(NotConnectedException()) }
        }
    }

    private companion object {
        const val HEAD_START = 400L
        const val RECONNECT_PAUSE = 250L
        const val HANDSHAKE_TIMEOUT = 10_000L
        const val REQUEST_TIMEOUT = 15_000L
        const val CONNECT_WAIT = 5_000L
        const val STARTUP_CHECK = 2_000L
        val STEADY = 30.seconds
        val BACKOFF = longArrayOf(500, 1_000, 2_000, 4_000, 7_000, 10_000)

        fun backoff(failures: Int): Long = BACKOFF[(failures - 1).coerceIn(0, BACKOFF.lastIndex)]
    }
}

private val JsonObject.type: String? get() = string("type")

private fun JsonObject.string(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull
