package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/**
 * The client against a server that speaks Home Assistant's WebSocket API: reconnects, access token refreshes with the
 * answers Home Assistant gives, and when discovery is due.
 */
class ConnectionTest {
    private val server = FakeServer()
    private val job = SupervisorJob()

    @Suppress("InjectDispatcher") // The threads App's scope gives the client.
    private val client = machineClient(CoroutineScope(job + Dispatchers.Default))

    @After
    fun close() {
        runBlocking { job.cancelAndJoin() }
        server.close()
    }

    @Test
    fun `an access token about to expire is refreshed before the socket signs in`() =
        connected(stale(server.home)) {
            assertEquals(FRESH, client.signIn.value?.accessToken)
            assertTrue(server.tokenRequests.single().contains("grant_type=refresh_token"))
        }

    @Test
    fun `a refresh token the server refuses means signed out`() =
        runBlocking {
            server.tokenAnswer = answer(BAD_REQUEST, """{"error":"invalid_grant"}""")
            client.restore(stale(server.home), emptyList())
            withTimeout(TIMEOUT) { client.signIn.first { it == null } }
            assertNull(client.home.value)
        }

    @Test
    fun `a refused refresh token keeps the sign-in, is not sent there again, and says it works only at home`() =
        runBlocking {
            server.tokenAnswer = answer(FORBIDDEN, """{"error":"access_denied","error_description":"Forbidden"}""")
            client.restore(stale(server.home), emptyList())
            withTimeout(TIMEOUT) { client.homeOnlyAway.first { it } }
            delay(RETRIES)
            assertNotNull(client.signIn.value)
            assertEquals(Connection.Reconnecting, client.connection.value)
            assertEquals(1, server.tokenRequests.size)
        }

    @Test
    fun `an unproven home address that rejects the refresh token does not sign out`() =
        runBlocking {
            server.tokenAnswer = answer(BAD_REQUEST, """{"error":"invalid_grant"}""")
            client.restore(stale(server.home.copy(id = ServerId("not-announced"))), emptyList())
            withTimeout(TIMEOUT) { client.homeOnlyAway.first { it } }
            delay(RETRIES)
            assertNotNull(client.signIn.value)
            assertEquals(1, server.tokenRequests.size)
        }

    @Test
    fun `an access token the server no longer accepts is refreshed once`() =
        runBlocking {
            client.restore(signIn(server.home, accessToken = "believed-valid"), emptyList())
            withTimeout(TIMEOUT) { client.connection.first { it == Connection.Connected } }
            assertEquals(FRESH, client.signIn.value?.accessToken)
            assertEquals(1, server.tokenRequests.size)
        }

    @Test
    fun `a server error during the refresh keeps the tokens and tries again`() =
        runBlocking {
            server.tokenAnswer = answer(SERVER_ERROR, "")
            client.restore(stale(server.home), emptyList())
            withTimeout(TIMEOUT) { while (server.tokenRequests.size < 2) delay(POLL) }
            assertEquals("stale", client.signIn.value?.accessToken)
            assertTrue(!client.homeOnlyAway.value)
        }

    @Test
    fun `a closed socket reconnects by itself and keeps the home meanwhile`() =
        connected(signIn(server.home, accessToken = FRESH)) {
            val before = client.home.value?.run { controls.keys }
            server.sockets.last().close(GOING_AWAY, null)
            client.connection.first { it == Connection.Reconnecting }
            assertEquals(before, client.home.value?.run { controls.keys })
            client.connection.first { it == Connection.Connected }
            assertEquals(2, server.sockets.size)
        }

    @Test
    fun `a server that goes away while judging the access token is tried again`() =
        runBlocking {
            server.faults += Fault.ClosesAfterAuthRequired
            server.faults += Fault.NotJson
            client.restore(signIn(server.home, accessToken = FRESH), emptyList())
            withTimeout(TIMEOUT) { client.connection.first { it == Connection.Connected } }
            assertEquals(3, server.sockets.size)
        }

    @Test
    fun `an entered local name that leads nowhere opens no sign-in page`() =
        runBlocking {
            val routes = MutableStateFlow(Routes(local = route(1, RouteKind.Local), internet = null))
            val client = client(routes, localNetworkAllowed = MutableStateFlow(true))
            assertNull(client.signInRequest(Address(isHttps = false, host = "nowhere.invalid.local", port = 8123)))
            val literal = client.signInRequest(Address(isHttps = false, host = "127.0.0.1", port = 8123))
            assertEquals("http://127.0.0.1:8123", literal?.run { origin.origin })
        }

    @Test
    fun `a sign-in reads the home name on its own socket and keeps serving that socket`() =
        runBlocking {
            server.tokenAnswer =
                MockResponse
                    .Builder()
                    .body("""{"access_token":"$FRESH","refresh_token":"r","token_type":"Bearer","expires_in":1800}""")
                    .build()
            val request = checkNotNull(client.signInRequest(server.home.internalAddress!!))
            val error = withTimeout(TIMEOUT) { client.completeSignIn(request, RedirectMatch.Code("code")) }
            assertNull(error)
            assertEquals("Maple House", client.signIn.value?.run { server.homeName })
            assertEquals(1, server.sockets.size)
        }

    @OptIn(ExperimentalCoroutinesApi::class) // advanceTimeBy, runCurrent
    @Test
    fun `discovery is due while not connected at home, and for a while after a local route appears on screen`() =
        runTest {
            val vpn = route(2, RouteKind.Vpn)
            val routes = MutableStateFlow(Routes(local = route(1, RouteKind.Local), internet = null))
            val allowed = MutableStateFlow(true)
            val started = MutableStateFlow(true)
            val state =
                ClientState(
                    routes = routes,
                    announcements = MutableStateFlow(emptyList()),
                    localNetworkAllowed = allowed,
                    started = started,
                    errorDuration = TIMEOUT,
                    scope = backgroundScope,
                )
            val due = state.discoveryDue().stateIn(backgroundScope, SharingStarted.Eagerly, initialValue = false)
            val dueAfter = { change: () -> Unit ->
                change()
                runCurrent()
                due.value
            }
            assertTrue(dueAfter {})
            assertFalse(dueAfter { allowed.value = false })
            assertTrue(dueAfter { allowed.value = true })
            assertTrue(dueAfter { state.connection.value = Connection.Connected })
            assertFalse(dueAfter { advanceTimeBy(PAST_ROUTE_WINDOW) })
            assertFalse(dueAfter { routes.value = Routes(local = null, internet = vpn) })
            assertTrue(dueAfter { routes.value = Routes(local = route(3, RouteKind.Local), internet = vpn) })
            assertFalse(dueAfter { advanceTimeBy(PAST_ROUTE_WINDOW) })
            started.value = false
            routes.value = Routes(local = route(4, RouteKind.Local), internet = vpn)
            assertFalse(dueAfter { advanceTimeBy(PAST_ROUTE_WINDOW) })
            assertTrue(dueAfter { started.value = true })
        }

    @Test
    fun `a restore without a sign-in forgets the last known home`() =
        connected(signIn(server.home, accessToken = FRESH)) {
            client.restore(null, emptyList())
            assertNull(client.home.value)
            assertNull(client.lastKnown())
        }

    @Suppress("InjectDispatcher") // The threads App's scope gives the client.
    private fun client(routes: StateFlow<Routes>, localNetworkAllowed: StateFlow<Boolean>) =
        HomeAssistantClient(
            lastKnown = null,
            routes = routes,
            announcements = MutableStateFlow(emptyList()),
            localNetworkAllowed = localNetworkAllowed,
            isStarted = MutableStateFlow(true),
            packageName = "io.github.hazymorning.zuhause",
            errorDuration = TIMEOUT,
            scope = CoroutineScope(job + Dispatchers.Default),
        )

    private fun connected(signIn: SignIn, block: suspend () -> Unit) =
        runBlocking {
            client.restore(signIn, emptyList())
            withTimeout(TIMEOUT) {
                client.connection.first { it == Connection.Connected }
                block()
            }
        }

    private fun stale(home: Server) = signIn(home, expiresAt = System.currentTimeMillis(), accessToken = "stale")

    private fun answer(code: Int, body: String) =
        MockResponse
            .Builder()
            .code(code)
            .body(body)
            .build()
}

private val TIMEOUT = 15.seconds
private val RETRIES = 2.5.seconds
private val POLL = 0.1.seconds

// Longer than the 10 s discovery runs for after a local route appears.
private val PAST_ROUTE_WINDOW = 11.seconds
private const val BAD_REQUEST = 400
private const val FORBIDDEN = 403
private const val SERVER_ERROR = 500
