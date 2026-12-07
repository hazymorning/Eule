package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ConcurrentLinkedQueue
import java.util.concurrent.CopyOnWriteArrayList

/** Home Assistant's WebSocket API over the recorded tidy instance; it accepts only the access token [FRESH]. */
internal class FakeServer : Dispatcher() {
    private val web =
        MockWebServer().apply {
            dispatcher = this@FakeServer
            start()
        }
    val sockets = CopyOnWriteArrayList<WebSocket>()

    /** How the next sockets go wrong, one entry per socket; sockets beyond them behave. */
    val faults = ConcurrentLinkedQueue<Fault>()
    val tokenRequests = CopyOnWriteArrayList<String>()

    /** Whether the signed-in user is an administrator, who alone may change an area. */
    @Volatile var isAdmin = true

    /** The bodies of the image uploads, and the area changes the server took. */
    val uploads = CopyOnWriteArrayList<String>()
    val areaUpdates = CopyOnWriteArrayList<JsonObject>()

    /** Every message the clients sent, in order. */
    val received = CopyOnWriteArrayList<JsonObject>()

    /** The notifications `persistent_notification/subscribe` sends first, by id, as JSON. */
    @Volatile var notifications = "{}"

    /** The issues `repairs/list_issues` answers with, as JSON. */
    @Volatile var issues = "[]"

    /** The texts `frontend/get_translations` answers with, by category, as JSON. */
    val translations = ConcurrentHashMap<String, String>()

    /** Whether the server keeps anything for its users, as Home Assistant's frontend has for some years. */
    @Volatile var keepsData = true

    /** What the server keeps for every user, by key, as JSON. */
    val systemData = ConcurrentHashMap<String, String>()

    /** What the server keeps for the user signed in alone, by key, as JSON. */
    val userData = ConcurrentHashMap<String, String>()

    // Who follows what is kept: by socket and subscription, and which keeping under which key.
    private val keptFollowers = CopyOnWriteArrayList<Follower>()
    var tokenAnswer: MockResponse =
        MockResponse.Builder().body("""{"access_token":"$FRESH","token_type":"Bearer","expires_in":1800}""").build()

    val home: Server
        get() =
            Server(
                id = null,
                homeName = "",
                internalAddress = Address(false, "127.0.0.1", web.port),
                externalAddresses = emptyList(),
            )

    override fun dispatch(request: RecordedRequest): MockResponse =
        when (request.url.encodedPath) {
            "/auth/token" -> {
                tokenRequests += request.body?.utf8().orEmpty()
                // A connection kept alive would hold close() up.
                tokenAnswer.newBuilder().setHeader(name = "Connection", value = "close").build()
            }

            "/api/image/upload" -> {
                val isSignedIn = request.headers["Authorization"] == "Bearer $FRESH"
                if (isSignedIn) uploads += request.body?.utf8().orEmpty()
                MockResponse
                    .Builder()
                    .code(if (isSignedIn) OK else UNAUTHORIZED)
                    .body("""{"id":"$UPLOADED","name":"room.jpg","content_type":"image/jpeg"}""")
                    .setHeader(name = "Connection", value = "close")
                    .build()
            }

            else -> {
                MockResponse.Builder().webSocketUpgrade(Listener()).build()
            }
        }

    override fun close() = web.close()

    private inner class Listener : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            sockets += webSocket
            when (faults.poll()) {
                Fault.ClosesAfterAuthRequired -> {
                    webSocket.send("""{"type":"auth_required"}""")
                    webSocket.close(GOING_AWAY, null)
                }

                Fault.NotJson -> {
                    webSocket.send("Service Unavailable")
                }

                null -> {
                    webSocket.send("""{"type":"auth_required"}""")
                }
            }
        }

        // Answers the client's close, as Home Assistant does; an unanswered close would hold the shutdown up.
        override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
            webSocket.close(code, null)
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val message = Json.parseToJsonElement(text).jsonObject
            received += message
            val id = (message["id"] as? JsonPrimitive)?.int ?: 0
            val type = message.getValue("type").jsonPrimitive.content
            val isFresh = (message["access_token"] as? JsonPrimitive)?.content == FRESH
            val reply =
                when (type) {
                    "auth" -> if (isFresh) """{"type":"auth_ok"}""" else """{"type":"auth_invalid"}"""
                    "subscribe_entities" -> "[${result(id, "null")},${event(id)}]"
                    "auth/current_user" -> result(id, """{"id":"user","name":"Tester","is_admin":$isAdmin}""")
                    "config/area_registry/update" -> updateArea(id, message)
                    "persistent_notification/subscribe" -> notificationsFirst(id)
                    "repairs/list_issues" -> result(id, """{"issues":$issues}""")
                    "frontend/get_translations" ->
                        result(id, """{"resources":${translations[message.text("category")] ?: "{}"}}""")
                    "frontend/subscribe_system_data" -> follow(Follower(webSocket, id, systemData, message.text("key")))
                    "frontend/set_system_data" -> if (isAdmin) keep(id, systemData, message) else refusal(id)
                    "frontend/subscribe_user_data" -> follow(Follower(webSocket, id, userData, message.text("key")))
                    "frontend/set_user_data" -> keep(id, userData, message)
                    in fixtures -> result(id, fixture(fixtures.getValue(type)))
                    else -> result(id, "null")
                }
            webSocket.send(reply)
        }
    }

    /** Sends [event] as an event of the subscription the client made with the message [id], on the last socket. */
    fun send(id: Int, event: String) {
        sockets.last().send(eventMessage(id, event))
    }

    /** The id of the last message the clients sent that [matches]. */
    fun idOf(matches: (JsonObject) -> Boolean): Int = received.last(matches).getValue("id").jsonPrimitive.int

    // Home Assistant sends the result, then every notification as current.
    private fun notificationsFirst(id: Int): String =
        "[${result(id, "null")},${eventMessage(id, """{"type":"current","notifications":$notifications}""")}]"

    // Home Assistant sends what it keeps before the result; one that keeps nothing refuses the subscription.
    private fun follow(follower: Follower): String {
        if (!keepsData) return refusal(follower.id)
        keptFollowers += follower
        val value = follower.kept[follower.key] ?: "null"
        return "[${eventMessage(follower.id, """{"value":$value}""")},${result(follower.id, "null")}]"
    }

    // Whoever follows what [kept] holds under the key hears at once. Only an administrator may keep something for
    // everyone, which the caller checks.
    private fun keep(id: Int, kept: MutableMap<String, String>, message: JsonObject): String {
        val key = message.text("key")
        val value = message.getValue("value").toString()
        kept[key] = value
        for (follower in keptFollowers) {
            if (follower.kept === kept && follower.key == key) {
                follower.socket.send(eventMessage(follower.id, """{"value":$value}"""))
            }
        }
        return result(id, "null")
    }

    // Home Assistant's require_admin: an administrator's change is taken and answered with the area, anyone else's
    // refused.
    private fun updateArea(id: Int, message: JsonObject): String {
        if (!isAdmin) return refusal(id)
        areaUpdates += message
        return result(id, """{"area_id":"${message.getValue("area_id").jsonPrimitive.content}"}""")
    }
}

/** The id the server gives an uploaded image. */
internal const val UPLOADED = "0123456789abcdef0123456789abcdef"

private const val OK = 200
private const val UNAUTHORIZED = 401

internal const val FRESH = "fresh"

internal const val GOING_AWAY = 1001

private fun result(id: Int, result: String) = """{"id":$id,"type":"result","success":true,"result":$result}"""

private fun eventMessage(id: Int, event: String) = """{"id":$id,"type":"event","event":$event}"""

private fun refusal(id: Int) =
    """{"id":$id,"type":"result","success":false,"error":{"code":"unauthorized","message":"Unauthorized"}}"""

private fun JsonObject.text(key: String): String = getValue(key).jsonPrimitive.content

// The recorded snapshot, sent as the event of this subscription.
private fun event(id: Int): String {
    val recorded = Json.parseToJsonElement(fixture("subscribe_entities")) as JsonArray
    return eventMessage(id, recorded[1].jsonObject.getValue("event").toString())
}

private fun fixture(name: String): String =
    checkNotNull(FakeServer::class.java.getResource("/tidy/$name.json")).readText()

private val fixtures =
    mapOf(
        "get_config" to "get_config",
        "config/floor_registry/list" to "floor_registry_list",
        "config/area_registry/list" to "area_registry_list",
        "config/device_registry/list" to "device_registry_list",
        "config/entity_registry/list" to "entity_registry_list",
    )

// A subscription to what the server keeps ([kept]) under [key], made with the message [id] on [socket].
private class Follower(val socket: WebSocket, val id: Int, val kept: Map<String, String>, val key: String)
