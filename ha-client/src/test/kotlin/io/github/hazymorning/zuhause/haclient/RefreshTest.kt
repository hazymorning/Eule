package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import mockwebserver3.MockResponse
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.time.Duration.Companion.seconds

/** How the client answers what the server says to a refresh token, with the bodies Home Assistant sends. */
class RefreshTest {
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
private const val BAD_REQUEST = 400
private const val FORBIDDEN = 403
private const val SERVER_ERROR = 500
