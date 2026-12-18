package io.github.hazymorning.malu.ha

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import java.net.ServerSocket
import java.util.concurrent.CopyOnWriteArrayList

class HaConnectionTest {
    private val server = MockWebServer()
    private val home = FakeHomeAssistant(token = "valid")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val upgrade = object : Dispatcher() {
        override fun dispatch(request: RecordedRequest) = MockResponse.Builder().webSocketUpgrade(home).build()
    }
    private lateinit var base: HttpUrl

    @Before
    fun start() {
        server.dispatcher = upgrade
        server.start()
        base = server.url("/")
    }

    @After
    fun stop() {
        scope.cancel()
        server.close()
    }

    private fun connection(store: EntityStore = EntityStore(), credentials: Credentials) =
        HaConnection(lazyOf(OkHttpClient()), scope, { listOf(base) }, credentials, store)

    @Test
    fun aRefusedLoginIsRenewedOnceAndThenNeedsANewLogin(): Unit = runBlocking {
        val asked = CopyOnWriteArrayList<Boolean>()
        val refused = CopyOnWriteArrayList<HttpUrl>()
        val connection = connection(
            credentials = object : Credentials {
                override suspend fun accessToken(base: HttpUrl, refresh: Boolean): String {
                    asked += refresh
                    return "expired"
                }

                override fun refused(base: HttpUrl) {
                    refused += base
                }
            },
        )
        connection.start()
        withTimeout(10_000) { connection.status.first { it == ConnectionStatus.LoginRequired } }
        assertEquals(listOf(false, true), asked)
        assertEquals(listOf(base, base), refused)
    }

    @Test
    fun aRetryAfterARefusedLoginConnectsWithTheNewOne(): Unit = runBlocking {
        var token = "expired"
        val connection = connection(credentials = { _, _ -> token })
        connection.start()
        withTimeout(10_000) { connection.status.first { it == ConnectionStatus.LoginRequired } }
        token = "valid"
        connection.retry()
        withTimeout(10_000) { connection.status.first { it is ConnectionStatus.Connected } }
        connection.stop()
    }

    @Test
    fun followingMoreSubscribesOnlyTheEntitiesNotFollowedYet(): Unit = runBlocking {
        val store = EntityStore()
        val connection = connection(store) { _, _ -> "valid" }
        connection.follow(setOf("light.kitchen", "sensor.unknown"))
        connection.start()
        withTimeout(10_000) { store.snapshot.first { it.live && "light.kitchen" in it.entities } }
        assertEquals(setOf("sensor.unknown"), store.snapshot.value.missing)
        connection.follow(setOf("light.kitchen", "light.hall", "sensor.later"))
        withTimeout(10_000) { store.snapshot.first { "light.hall" in it.entities } }
        assertEquals(listOf(listOf("light.kitchen", "sensor.unknown"), listOf("light.hall", "sensor.later")), home.subscriptions)
        assertEquals(setOf("sensor.unknown", "sensor.later"), store.snapshot.value.missing)
        assertEquals("on", store.snapshot.value.entities.getValue("light.kitchen").state)
        connection.stop()
    }

    @Test
    fun entitiesLetGoStaySubscribedSoOnlyNewOnesAreAskedFor(): Unit = runBlocking {
        val store = EntityStore()
        val connection = connection(store) { _, _ -> "valid" }
        connection.follow(setOf("light.kitchen", "light.hall"))
        connection.start()
        withTimeout(10_000) { store.snapshot.first { "light.hall" in it.entities } }
        // The catalog arrives: the IDs of the last run are let go, and the library names one more.
        connection.follow(setOf("light.kitchen", "sensor.new"))
        withTimeout(10_000) { store.snapshot.first { "sensor.new" in it.missing } }
        // A page asks again for an entity that was let go.
        connection.follow(setOf("light.kitchen", "light.hall", "sensor.new", "sensor.later"))
        withTimeout(10_000) { store.snapshot.first { "sensor.later" in it.missing } }
        assertEquals(listOf(listOf("light.hall", "light.kitchen"), listOf("sensor.new"), listOf("sensor.later")), home.subscriptions)
        connection.stop()
    }

    @Test
    fun aChangedCertificateIsToldOverOtherFailuresUntilTheNewOneIsTrusted(): Unit = runBlocking {
        val shown = HeldCertificate.Builder().commonName("homeassistant").build()
        MockWebServer().use { secure ->
            secure.useHttps(HandshakeCertificates.Builder().heldCertificate(shown).build().sslSocketFactory())
            secure.dispatcher = upgrade
            secure.start()
            val url = secure.url("/")
            // The address tried second fails last, as nothing listens there.
            val nowhere = url.newBuilder().port(ServerSocket(0).use { it.localPort }).build()
            val before = HeldCertificate.Builder().commonName("homeassistant").build()
            var trusted = listOf(TrustedCertificate(url.host, url.port, ServerTrust.sha256(before.certificate)))
            val client = httpClient(ServerTrust { trusted })
            val connection = HaConnection(lazyOf(client), scope, { listOf(url, nowhere) }, { _, _ -> "valid" }, EntityStore())
            connection.start()
            val changed = withTimeout(10_000) { connection.status.first { it is ConnectionStatus.CertificateChanged } }
            assertEquals(ConnectionStatus.CertificateChanged(url.host, url.port, shown.certificate), changed)
            trusted = listOf(TrustedCertificate(url.host, url.port, ServerTrust.sha256(shown.certificate)))
            connection.retry()
            withTimeout(10_000) { connection.status.first { it is ConnectionStatus.Connected } }
            connection.stop()
        }
    }

    /** Home Assistant's websocket as far as the connection uses it, with two lights. */
    private class FakeHomeAssistant(private val token: String) : WebSocketListener() {
        private val states = mapOf("light.kitchen" to "on", "light.hall" to "off")
        val subscriptions = CopyOnWriteArrayList<List<String>>()

        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send("""{"type":"auth_required","ha_version":"2026.12.0"}""")
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val message = HaJson.parseToJsonElement(text).jsonObject
            val id = message["id"]?.jsonPrimitive?.intOrNull
            when (message["type"]?.jsonPrimitive?.content) {
                "auth" -> {
                    val valid = message["access_token"]?.jsonPrimitive?.content == token
                    webSocket.send(if (valid) """{"type":"auth_ok"}""" else """{"type":"auth_invalid","message":"Invalid access token"}""")
                }
                "subscribe_entities" -> {
                    val ids = message.getValue("entity_ids").jsonArray.map { it.jsonPrimitive.content }
                    subscriptions += ids
                    webSocket.send("""{"id":$id,"type":"result","success":true,"result":null}""")
                    val added = ids.filter { it in states }.joinToString(",") { """"$it":{"s":"${states.getValue(it)}","a":{},"lc":1700000000}""" }
                    webSocket.send("""{"id":$id,"type":"event","event":{"a":{$added}}}""")
                }
                "get_config" -> webSocket.send("""{"id":$id,"type":"result","success":true,"result":{"state":"RUNNING"}}""")
                else -> webSocket.send("""{"id":$id,"type":"result","success":true,"result":null}""")
            }
        }
    }
}
