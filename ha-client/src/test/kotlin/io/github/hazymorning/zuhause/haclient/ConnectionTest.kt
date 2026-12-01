package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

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
        connected(signIn(server.home, expiresAt = System.currentTimeMillis(), accessToken = "stale")) {
            assertEquals(FRESH, client.signIn.value?.accessToken)
            assertTrue(server.tokenRequests.single().contains("grant_type=refresh_token"))
        }

    @Test
    fun `a refresh token the server refuses means signed out`() =
        runBlocking {
            server.tokenAnswer =
                MockResponse
                    .Builder()
                    .code(BAD_REQUEST)
                    .body("""{"error":"invalid_grant"}""")
                    .build()
            val stale = signIn(server.home, expiresAt = System.currentTimeMillis(), accessToken = "stale")
            client.restore(stale, emptyList())
            withTimeout(TIMEOUT) { client.signIn.first { it == null } }
            assertNull(client.home.value)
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

    @Test
    fun `discovery is due at home while not connected, and never without the local network permission`() =
        runBlocking<Unit> {
            val allowed = MutableStateFlow(true)
            val atHome = client(MutableStateFlow(Routes(local = route(1, RouteKind.Local), internet = null)), allowed)
            withTimeout(TIMEOUT) { atHome.discoveryDue.first { it } }
            allowed.value = false
            withTimeout(TIMEOUT) { atHome.discoveryDue.first { !it } }
        }

    @Test
    fun `discovery is due when a local route appears while connected away`() =
        runBlocking {
            val vpn = route(2, RouteKind.Vpn)
            val routes = MutableStateFlow(Routes(local = null, internet = vpn))
            val away = client(routes, MutableStateFlow(true))
            away.restore(signIn(server.home, accessToken = FRESH), emptyList())
            withTimeout(TIMEOUT) { away.connection.first { it == Connection.Connected } }
            assertFalse(away.discoveryDue.value)
            routes.value = Routes(local = route(1, RouteKind.Local), internet = vpn)
            withTimeout(TIMEOUT) { away.discoveryDue.first { it } }
            assertEquals(Connection.Connected, away.connection.value)
        }

    @Test
    fun `discovery is due when the app returns after a local route appeared in the background`() =
        runBlocking<Unit> {
            val vpn = route(2, RouteKind.Vpn)
            val routes = MutableStateFlow(Routes(local = null, internet = vpn))
            val started = MutableStateFlow(false)

            @Suppress("InjectDispatcher") // The threads App's scope gives the client.
            val scope = CoroutineScope(job + Dispatchers.Default)
            val state =
                ClientState(
                    routes = routes,
                    announcements = MutableStateFlow(emptyList()),
                    localNetworkAllowed = MutableStateFlow(true),
                    started = started,
                    errorDuration = TIMEOUT,
                    scope = scope,
                )
            state.connection.value = Connection.Connected
            val due = state.discoveryDue().stateIn(scope, SharingStarted.Eagerly, initialValue = false)
            routes.value = Routes(local = route(1, RouteKind.Local), internet = vpn)
            delay(PAST_ROUTE_WINDOW)
            started.value = true
            withTimeout(TIMEOUT) { due.first { it } }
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
}

private val TIMEOUT = 10.seconds

// Longer than the 10 s discovery runs for after a local route appears.
private val PAST_ROUTE_WINDOW = 11.seconds
private const val BAD_REQUEST = 400
