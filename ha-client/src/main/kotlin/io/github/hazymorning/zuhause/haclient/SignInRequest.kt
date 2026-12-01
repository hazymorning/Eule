package io.github.hazymorning.zuhause.haclient

import java.net.URLDecoder
import java.net.URLEncoder
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64

/**
 * One load of Home Assistant's sign-in page at [origin]. While [bindsToHome], the page must run on the local
 * route [routeId]. Each request has its own `state` and PKCE verifier.
 */
@Suppress("LongParameterList") // A request holds its page, its route and its PKCE secrets.
public class SignInRequest internal constructor(
    public val origin: Address,
    public val routeId: Long?,
    public val bindsToHome: Boolean,
    internal val clientId: String,
    private val state: String,
    internal val verifier: String,
    internal val server: Server?,
) {
    public val pageUri: String
        get() {
            val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
            val challenge = base64Url(digest)
            val parameters =
                listOf(
                    "response_type" to "code",
                    "client_id" to clientId,
                    "redirect_uri" to clientId,
                    "state" to state,
                    "code_challenge" to challenge,
                    "code_challenge_method" to "S256",
                )
            val query = parameters.joinToString("&") { (key, value) -> "$key=${encoded(value)}" }
            return "${origin.origin}/auth/authorize?$query"
        }

    /**
     * Whether a page load is our redirect, and with which code. Extra parameters such as `storeToken` are ignored.
     * Any other address is not looked into, so a malformed link elsewhere on the page never fails here.
     */
    public fun match(uri: String): RedirectMatch {
        if (!uri.startsWith(clientId)) return RedirectMatch.None
        val parameters = if (uri.startsWith("$clientId?")) queryOf(uri.substringAfter('?')) else null
        val code = parameters?.get("code")
        val isOurs = MessageDigest.isEqual(parameters?.get("state").orEmpty().toByteArray(), state.toByteArray())
        return if (isOurs && code != null) RedirectMatch.Code(code) else RedirectMatch.StateMismatch
    }

    internal companion object {
        /**
         * A request whose client id is the origin with the package name as path, or the loopback origin
         * for a public IP literal, which Home Assistant accepts only when it is the address in the request.
         */
        fun create(
            origin: Address,
            routeId: Long?,
            bindsToHome: Boolean,
            packageName: String,
            server: Server?,
        ): SignInRequest {
            val literal = Address.literal(origin.host)
            val clientOrigin = if (literal == null || literal.isLocal()) origin.origin else LOOPBACK_ORIGIN
            return SignInRequest(
                origin = origin,
                routeId = routeId,
                bindsToHome = bindsToHome,
                clientId = "$clientOrigin/$packageName",
                state = base64Url(random(STATE_BYTES)),
                verifier = base64Url(random(VERIFIER_BYTES)),
                server = server,
            )
        }
    }
}

private fun random(size: Int): ByteArray = ByteArray(size).also(SecureRandom()::nextBytes)

private fun encoded(value: String): String = URLEncoder.encode(value, UTF_8)

// Null when a parameter cannot be decoded: a redirect we cannot read is not ours.
private fun queryOf(query: String): Map<String, String>? =
    try {
        query.split('&').associate { parameter ->
            decoded(parameter.substringBefore('=')) to decoded(parameter.substringAfter('=', ""))
        }
    } catch (_: IllegalArgumentException) {
        null
    }

private fun decoded(value: String): String = URLDecoder.decode(value, UTF_8)

private fun base64Url(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)

private const val UTF_8 = "UTF-8"
private const val LOOPBACK_ORIGIN = "http://127.0.0.1"
private const val STATE_BYTES = 16
private const val VERIFIER_BYTES = 48
