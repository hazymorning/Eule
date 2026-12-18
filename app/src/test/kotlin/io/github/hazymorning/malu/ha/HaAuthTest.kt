package io.github.hazymorning.malu.ha

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.io.IOException

class HaAuthTest {
    private val server = MockWebServer()
    private val auth = HaAuth(lazyOf(OkHttpClient()))
    private val tokens = Tokens("old", "refresh", 0)

    @Before
    fun start() {
        server.start()
    }

    @After
    fun stop() {
        server.close()
    }

    private fun answer(code: Int, body: String) {
        server.enqueue(MockResponse.Builder().code(code).addHeader("Content-Type", "application/json").body(body).build())
    }

    private fun refreshed(): Tokens = runBlocking { auth.refresh(server.url("/"), tokens) }

    @Test
    fun onlyHomeAssistantsOwnAnswerThatTheGrantIsVoidEndsTheLogin() {
        answer(400, """{"error":"invalid_grant","error_description":"Invalid refresh token"}""")
        assertThrows(AuthRejectedException::class.java) { refreshed() }
        val others = listOf(403 to "<html><body>Forbidden</body></html>", 401 to """{"error":"invalid_grant"}""", 400 to """{"error":"slow_down"}""", 502 to "")
        for ((code, body) in others) {
            answer(code, body)
            val failure = assertThrows(IOException::class.java) { refreshed() }
            assertEquals("HTTP $code", failure.message)
        }
    }

    @Test
    fun aRenewedLoginKeepsItsRefreshToken() {
        answer(200, """{"access_token":"new","expires_in":1800,"token_type":"Bearer"}""")
        val renewed = refreshed()
        assertEquals(Tokens("new", "refresh", renewed.expiresAt), renewed)
        assertTrue(renewed.expiresAt > System.currentTimeMillis() + 1_700_000)
        val sent = server.takeRequest().body?.utf8().orEmpty()
        assertTrue(sent, "grant_type=refresh_token" in sent && "refresh_token=refresh" in sent)
    }

    @Test
    fun anAnswerThatIsNoTokenIsAFailure() {
        answer(200, "<html>Welcome</html>")
        assertThrows(IOException::class.java) { refreshed() }
    }

    @Test
    fun onlyTheRedirectToTheAppWithItsOwnStateCarriesTheCode() {
        assertEquals("abc", auth.codeFromRedirect("${HaAuth.REDIRECT_URI}?code=abc&state=s1", "s1")?.getOrNull())
        assertTrue(auth.codeFromRedirect("${HaAuth.REDIRECT_URI}?code=abc&state=s2", "s1")?.exceptionOrNull() is AuthRejectedException)
        assertTrue(auth.codeFromRedirect("${HaAuth.REDIRECT_URI}?error=access_denied&state=s1", "s1")?.exceptionOrNull() is AuthRejectedException)
        assertNull(auth.codeFromRedirect("https://malu.localhost/elsewhere?code=abc&state=s1", "s1"))
        assertNull(auth.codeFromRedirect("https://example.org/auth-callback?code=abc&state=s1", "s1"))
        assertNull(auth.codeFromRedirect("not an address", "s1"))
    }
}
