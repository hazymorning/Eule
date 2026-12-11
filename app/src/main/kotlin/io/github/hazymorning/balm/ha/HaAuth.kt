package io.github.hazymorning.balm.ha

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException

data class Tokens(val accessToken: String, val refreshToken: String, val expiresAt: Long)

/** The server refused a code or refresh token: only a new login helps. */
class AuthRejectedException(message: String) : Exception(message)

/**
 * Home Assistant's OAuth flow for this app. Home Assistant only accepts a redirect URI on the client ID's host, and
 * this app has no website, so both sit on a `localhost` name: the login WebView catches the redirect before it is
 * loaded, and should anything ever load it, it could only reach the phone itself.
 */
class HaAuth(private val http: OkHttpClient, private val clock: () -> Long = System::currentTimeMillis) {

    fun authorizeUrl(base: HttpUrl, state: String): HttpUrl = base.newBuilder()
        .encodedPath("/auth/authorize")
        .addQueryParameter("response_type", "code")
        .addQueryParameter("client_id", CLIENT_ID)
        .addQueryParameter("redirect_uri", REDIRECT_URI)
        .addQueryParameter("state", state)
        .build()

    /** The code from a navigation to the redirect URI, or null when [url] is any other address. */
    fun codeFromRedirect(url: String, state: String): Result<String>? {
        val parsed = url.toHttpUrlOrNull() ?: return null
        if (parsed.host != REDIRECT_HOST || parsed.encodedPath != REDIRECT_PATH) return null
        val code = parsed.queryParameter("code")
        return when {
            parsed.queryParameter("state") != state -> Result.failure(AuthRejectedException("state"))
            code.isNullOrEmpty() -> Result.failure(AuthRejectedException(parsed.queryParameter("error") ?: "code"))
            else -> Result.success(code)
        }
    }

    suspend fun exchange(base: HttpUrl, code: String): Tokens {
        val response = token(base, FormBody.Builder().add("grant_type", "authorization_code").add("code", code))
        return Tokens(response.accessToken, response.refreshToken ?: throw AuthRejectedException("refresh_token"), expiry(response))
    }

    /** A fresh access token; the refresh token stays the same. */
    suspend fun refresh(base: HttpUrl, refreshToken: String): Tokens {
        val response = token(base, FormBody.Builder().add("grant_type", "refresh_token").add("refresh_token", refreshToken))
        return Tokens(response.accessToken, refreshToken, expiry(response))
    }

    suspend fun revoke(base: HttpUrl, refreshToken: String) {
        val request = Request.Builder()
            .url(base.newBuilder().encodedPath("/auth/revoke").build())
            .post(FormBody.Builder().add("token", refreshToken).build())
            .build()
        http.newCall(request).await().close()
    }

    private suspend fun token(base: HttpUrl, form: FormBody.Builder): TokenResponse {
        val request = Request.Builder()
            .url(base.newBuilder().encodedPath("/auth/token").build())
            .post(form.add("client_id", CLIENT_ID).build())
            .build()
        http.newCall(request).await().use { response ->
            val body = response.body.string()
            if (response.code in 400..403) throw AuthRejectedException("HTTP ${response.code}")
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return HaJson.decodeFromString(TokenResponse.serializer(), body)
        }
    }

    private fun expiry(response: TokenResponse) = clock() + response.expiresIn * 1000L

    @Serializable
    private data class TokenResponse(
        @SerialName("access_token") val accessToken: String,
        @SerialName("expires_in") val expiresIn: Long,
        @SerialName("refresh_token") val refreshToken: String? = null,
    )

    companion object {
        private const val REDIRECT_HOST = "balm.localhost"
        private const val REDIRECT_PATH = "/auth-callback"
        const val CLIENT_ID = "https://$REDIRECT_HOST/"
        const val REDIRECT_URI = "https://$REDIRECT_HOST$REDIRECT_PATH"
    }
}
