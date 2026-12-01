package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.IOException
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * The connection sequence (5.2.2) over the candidates of S9: wait until the socket is wanted and a route exists,
 * try each candidate, serve one pass, and retry.
 */
internal class ConnectionLoop(private val state: ClientState, private val authenticator: Authenticator) {
    // A pass runs on one thread, so its bookkeeping needs no locks; the client owns this lane.
    @Suppress("InjectDispatcher") // :app passes only its scope (5.2.1); the lane is the client's own concern.
    private val serial = Dispatchers.Default.limitedParallelism(1)

    @Volatile private var localSince = TimeSource.Monotonic.markNow()

    /** The candidate the connection uses now. */
    @Volatile var active: AddressCandidate? = null
        private set

    /** Keeps the socket while signed in and the app is on screen, or left it less than the background grace ago. */
    @OptIn(ExperimentalCoroutinesApi::class) // transformLatest
    suspend fun run() {
        val onScreen =
            state.started.transformLatest { started ->
                if (!started) delay(BACKGROUND_GRACE)
                emit(started)
            }
        val signedIn = state.signIn.map { it != null }
        combine(flow = signedIn, flow2 = onScreen) { isSignedIn, isOnScreen -> isSignedIn && isOnScreen }
            .distinctUntilChanged()
            .collectLatest { wanted -> if (wanted) connect() else waitUnwanted() }
    }

    /** A new local route starts a new discovery window and forgets refusals (S7, S9.1). */
    suspend fun followRoutes(onChange: suspend () -> Unit) {
        state.routes.map { routes -> routes.local?.id to routes.internet?.id }.distinctUntilChanged().collect {
            localSince = TimeSource.Monotonic.markNow()
            authenticator.refused.value = emptySet()
            onChange()
        }
    }

    /** Learns the server's id and its current home address from its announcements (S9.4 trigger 4, S9.5). */
    suspend fun followAnnouncements(onSeen: suspend () -> Unit) {
        state.announcements.collect { announcements ->
            val server = state.signIn.value?.server
            val announcement = server?.let { known -> announcements.find { it.isOf(known) || it.describes(known) } }
            if (server != null && announcement != null) {
                val https = server.internalAddress?.takeIf { it.isHttps }
                val internal = https ?: announcement.literalAddress() ?: server.internalAddress
                val learned = server.copy(id = announcement.toServer()?.id, internalAddress = internal)
                if (learned != server) state.signIn.update { signIn -> signIn?.copy(server = learned) }
                onSeen()
            }
        }
    }

    private suspend fun waitUnwanted() {
        state.routes.collect { routes ->
            state.connection.value = if (routes.isEmpty) Connection.Offline else Connection.Reconnecting
        }
    }

    private suspend fun connect() {
        var attempt = 0
        while (true) {
            if (state.routes.value.isEmpty) {
                state.connection.value = Connection.Offline
                state.routes.first { !it.isEmpty }
            }
            state.connection.value = Connection.Reconnecting
            val signIn = state.signIn.value ?: return
            attempt = if (pass(signIn)) 1 else attempt + 1
            state.connection.value = if (state.routes.value.isEmpty) Connection.Offline else Connection.Reconnecting
            // The frontend's own delay: a second per failed attempt, at most five; at once on a route change.
            withTimeoutOrNull(attempt.coerceAtMost(MAX_DELAY_SECONDS).seconds) { state.routes.drop(1).first() }
        }
    }

    // Serves the first candidate that signs in; true when one did.
    @Suppress("TooGenericExceptionCaught") // A pass is the one boundary that catches (5.5): I/O and server data fail.
    private suspend fun pass(signIn: SignIn): Boolean {
        val (candidate, socket) = firstSignedIn(candidatesAfterDiscovery(signIn)) ?: return false
        active = candidate
        state.activeAddress.value = ActiveAddress(candidate.address, candidate.isInternal)
        try {
            withContext(serial) {
                coroutineScope {
                    launch { awaitRouteLost(candidate) }
                    launch { awaitHomeAddress(candidate) }
                    ConnectionPass(socket, state).serve()
                }
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (_: Exception) {
            // An ordinary close: the loop reconnects.
        } finally {
            socket.close()
            active = null
            state.activeAddress.value = null
            state.update(HomeInput.ConnectionLost)
        }
        return true
    }

    // While the server may still announce itself on the local route, wait for it, up to the discovery window.
    private suspend fun candidatesAfterDiscovery(signIn: SignIn): List<AddressCandidate> {
        var found = emptyList<AddressCandidate>()
        var isWindowOver = false
        while (found.isEmpty() && !isWindowOver) {
            isWindowOver = localSince.elapsedNow() >= DISCOVERY_WINDOW
            found =
                candidates(
                    signIn = signIn,
                    routes = state.routes.value,
                    announcements = state.announcements.value,
                    localNetworkAllowed = state.localNetworkAllowed.value,
                    discoveryWindowOver = isWindowOver,
                ).filter { it.address to it.route.id !in authenticator.refused.value }
            if (found.isEmpty() && !isWindowOver) {
                withTimeoutOrNull(DISCOVERY_WINDOW - localSince.elapsedNow()) {
                    state.announcements.first { announcements -> announcements.any { it.isOf(signIn.server) } }
                }
            }
        }
        return found
    }

    private suspend fun firstSignedIn(candidates: List<AddressCandidate>): Pair<AddressCandidate, Socket>? {
        for (candidate in candidates) {
            val socket = authenticator.authenticate(candidate)
            if (socket != null) return candidate to socket
        }
        return null
    }

    private suspend fun awaitRouteLost(candidate: AddressCandidate) {
        state.routes.first { it.local?.id != candidate.route.id && it.internet?.id != candidate.route.id }
        throw IOException("The route of the connection was lost")
    }

    // Coming home while connected from away: the next pass takes the home address (S9.4 trigger 2).
    private suspend fun awaitHomeAddress(candidate: AddressCandidate) {
        val server = state.signIn.value?.server
        if (candidate.isInternal || server == null) return
        state.announcements.first { announcements ->
            val local = state.routes.value.local
            local != null && announcements.any { it.isOf(server) && it.isOn(local) }
        }
        throw IOException("The server is reachable at home")
    }
}

private val Routes.isEmpty: Boolean get() = local == null && internet == null

// An entered server is known by an address until it is seen announcing its id (S9.5).
private fun Announcement.describes(server: Server): Boolean {
    val addresses = listOfNotNull(server.internalAddress) + server.externalAddresses
    val announced = listOfNotNull(text("internal_url"), text("external_url")).mapNotNull(Address::fromUrl)
    val isHostInUse = hostAddresses.any { addressOf(it) == server.internalAddress }
    return server.id == null && (isHostInUse || announced.any { it in addresses })
}

private val BACKGROUND_GRACE = 5.seconds
private val DISCOVERY_WINDOW = 3.seconds
private const val MAX_DELAY_SECONDS = 5
