package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AuthInvalidMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthOkMessage
import io.github.hazymorning.zuhause.haclient.protocol.ServerMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Signs a socket in with the access token, refreshing it first where needed. A refused refresh token is never sent
 * to the same address and route again.
 */
internal class Authenticator(private val state: ClientState) {
    /** Address and route pairs that refused the refresh token; never retried until the routes change. */
    val refused = MutableStateFlow<Set<Pair<Address, Long>>>(emptySet())
    private val refreshing = Mutex()

    /** A socket on [candidate] past `auth_ok`, or null when it does not answer or refuses. */
    suspend fun authenticate(candidate: AddressCandidate): Socket? {
        val http = state.http.routed(candidate.route, candidate.address, candidate.route.timeout)
        var invalidAnswers = 0
        var socket: Socket? = null
        while (socket == null && invalidAnswers <= MAX_INVALID_ANSWERS) {
            val opened = Socket.open(http, candidate.address, candidate.route.timeout) ?: break
            var reply: ServerMessage? = null
            try {
                val usable = usableSignIn(candidate, isRefreshNeeded = invalidAnswers > 0)
                reply = usable?.let { signIn -> opened.reply(signIn.accessToken, candidate.route.timeout) }
            } finally {
                if (reply != AuthOkMessage) opened.close()
            }
            if (reply == AuthOkMessage) socket = opened
            invalidAnswers = if (reply is AuthInvalidMessage) invalidAnswers + 1 else MAX_INVALID_ANSWERS + 1
        }
        return socket
    }

    // The server may close or the link may drop between auth_required and auth_ok, for example while Home
    // Assistant restarts or after its own sign-in timeout: then this candidate did not answer.
    private suspend fun Socket.reply(accessToken: String, timeout: Duration): ServerMessage? =
        try {
            authenticate(accessToken)
            withTimeoutOrNull(timeout) { receive().firstOrNull() }
        } catch (_: IOException) {
            null
        } catch (_: IllegalArgumentException) {
            null // not a frame of Home Assistant's; SerializationException is one too
        }

    /** Runs [block] with a client for [candidate] and a valid access token; null when there is none. */
    suspend fun <T> withAccessToken(candidate: AddressCandidate, block: suspend (OkHttpClient, String) -> T?): T? {
        val usable = usableSignIn(candidate, isRefreshNeeded = false) ?: return null
        return block(state.http.routed(candidate.route, candidate.address, candidate.route.timeout), usable.accessToken)
    }

    private suspend fun usableSignIn(candidate: AddressCandidate, isRefreshNeeded: Boolean): SignIn? {
        val signIn = state.signIn.value
        return if (signIn != null && (signIn.expiresSoon || isRefreshNeeded)) refresh(candidate, signIn) else signIn
    }

    // Once for all callers; a refusal is never retried on the same address and route, because Home Assistant
    // counts each one towards its ban.
    private suspend fun refresh(candidate: AddressCandidate, stale: SignIn): SignIn? =
        refreshing.withLock {
            val current = state.signIn.value
            when {
                current == null -> null
                current.accessToken != stale.accessToken && !current.expiresSoon -> current
                current.isHomeOnly && !candidate.isInternal -> null
                else -> refreshOn(candidate, current)
            }
        }

    private suspend fun refreshOn(candidate: AddressCandidate, signIn: SignIn): SignIn? {
        val form =
            mapOf(
                "grant_type" to "refresh_token",
                "refresh_token" to signIn.refreshToken,
                "client_id" to signIn.clientId,
            )
        val http = state.http.routed(candidate.route, candidate.address, REFRESH_TIMEOUT)
        val answer = http.requestTokens(candidate.address, form)
        val now = System.currentTimeMillis()
        val refreshed =
            answer.tokens?.let { tokens ->
                signIn.copy(
                    accessToken = tokens.accessToken,
                    accessTokenExpiresAt = now + tokens.expiresIn.seconds.inWholeMilliseconds,
                    lastUsedAt = now,
                )
            }
        val isRefused = answer.status == BAD_REQUEST || answer.status == FORBIDDEN
        when {
            refreshed != null -> state.signIn.value = refreshed
            answer.status == BAD_REQUEST && candidate.proof != AddressProof.Unproven -> state.forget()
            isRefused -> refused.update { pairs -> pairs + candidate.key }
        }
        return refreshed
    }
}

private val SignIn.expiresSoon: Boolean
    get() = accessTokenExpiresAt - System.currentTimeMillis() < REFRESH_MARGIN.inWholeMilliseconds

private val REFRESH_MARGIN = 60.seconds
private val REFRESH_TIMEOUT = 10.seconds
private const val MAX_INVALID_ANSWERS = 2
private const val BAD_REQUEST = 400
private const val FORBIDDEN = 403
