package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.ConnectionStatus
import io.github.hazymorning.malu.ha.EntityStore
import io.github.hazymorning.malu.ha.HaConnection
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import mockwebserver3.Dispatcher
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.junit.After
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CatalogStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val server = MockWebServer()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    /** The socket and ID of the actions asked for, which the test answers itself. */
    private val actionsAsked = CompletableDeferred<Pair<WebSocket, Int>>()

    private val home = object : WebSocketListener() {
        override fun onOpen(webSocket: WebSocket, response: Response) {
            webSocket.send("""{"type":"auth_required"}""")
        }

        override fun onMessage(webSocket: WebSocket, text: String) {
            val message = HaJson.parseToJsonElement(text).jsonObject
            val id = message["id"]?.jsonPrimitive?.int
            when (message["type"]?.jsonPrimitive?.content) {
                "auth" -> webSocket.send("""{"type":"auth_ok"}""")
                "get_services" -> actionsAsked.complete(webSocket to checkNotNull(id))
                "get_states" -> webSocket.send("""{"id":$id,"type":"result","success":true,"result":[]}""")
                else -> webSocket.send("""{"id":$id,"type":"result","success":true,"result":null}""")
            }
        }
    }

    @After
    fun stop() {
        scope.cancel()
        server.close()
    }

    @Test
    fun aCatalogThatArrivesAfterTheStoreWasClearedIsDropped(): Unit = runBlocking {
        server.dispatcher = object : Dispatcher() {
            override fun dispatch(request: RecordedRequest) = MockResponse.Builder().webSocketUpgrade(home).build()
        }
        server.start()
        val base = server.url("/")
        val connection = HaConnection(lazyOf(OkHttpClient()), scope, { listOf(base) }, { _, _ -> "token" }, EntityStore())
        connection.start()
        withTimeout(10_000) { connection.status.first { it is ConnectionStatus.Connected } }
        val store = CatalogStore(File(folder.root, "catalog.json"), connection, scope)

        val refresh = async { runCatching { store.refresh() } }
        val (socket, id) = withTimeout(10_000) { actionsAsked.await() }
        store.clear()
        socket.send("""{"id":$id,"type":"result","success":true,"result":{}}""")

        assertTrue(withTimeout(10_000) { refresh.await() }.isFailure)
        assertNull(store.catalog.value)
        connection.stop()
    }
}
