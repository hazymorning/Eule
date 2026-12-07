package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.random.Random
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * The connection sequence over the address candidates: wait until the socket is wanted and a route exists, try each
 * candidate in order, serve the first that signs in, and retry with a growing delay.
 */
internal class ConnectionLoop(private val state: ClientState, private val authenticator: Authenticator) {
    /** The one thread a pass runs on, so its bookkeeping needs no locks; the client owns this lane. */
    @Suppress("InjectDispatcher") // :app passes only its scope; the lane is the client's own concern.
    val serial = Dispatchers.Default.limitedParallelism(1)

    @Volatile private var localSince = TimeSource.Monotonic.markNow()

    // Whether the pass that ended last was ended by a refresh, so that the next one starts at once.
    @Volatile private var isRefreshing = false

    // Home addresses that failed to take over from an address away since the routes last changed; not tried again.
    private val failedAtHome = MutableStateFlow<Set<Pair<Address, Long>>>(emptySet())

    /** The candidate the connection uses now. */
    @Volatile var active: AddressCandidate? = null
        private set

    private val servingPass = MutableStateFlow<ConnectionPass?>(null)

    /** The pass serving the socket in use, for a question or a subscription of the client's own. */
    val serving: StateFlow<ConnectionPass?> = servingPass.asStateFlow()

    /** Whether the server has had its time to announce itself on the current local route. */
    val isDiscoveryWindowOver: Boolean get() = localSince.elapsedNow() >= DISCOVERY_WINDOW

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

    /** A new route starts a new discovery window and forgets refusals and failed home addresses. */
    suspend fun followRoutes(onChange: suspend () -> Unit) {
        state.routes.map { routes -> routes.local?.id to routes.internet?.id }.distinctUntilChanged().collect {
            localSince = TimeSource.Monotonic.markNow()
            authenticator.refused.value = emptySet()
            failedAtHome.value = emptySet()
            onChange()
        }
    }

    /** Returns once the server has had its time to announce itself on the current local route. */
    suspend fun awaitDiscoveryWindow() = delay(DISCOVERY_WINDOW - localSince.elapsedNow())

    /** Learns the server's id and its current home address from its announcements, without reconnecting. */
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

    // Passes run in this scope, so a pass that takes over from another outlives the one it replaces.
    private suspend fun connect() =
        coroutineScope {
            var attempt = 0
            // A sign-in has just signed a socket in on the address it used: that one is served first.
            var next =
                state.firstSocket.getAndSet(null)?.let { (candidate, socket) ->
                    RunningPass.start(
                        scope = this + serial,
                        state = state,
                        candidate = candidate,
                        socket = socket,
                        isWriting = true,
                    )
                }
            while (true) {
                if (state.routes.value.isEmpty) {
                    state.connection.value = Connection.Offline
                    state.routes.first { !it.isEmpty }
                }
                val signIn = state.signIn.value ?: break
                val running = next ?: firstSignedIn(this, signIn)
                next = running?.let { follow(this, it) }
                attempt = if (next == null) waitToRetry(attempt, running, signIn) else 0
            }
        }

    // Waits before the next attempt and returns its number. The delays start again once a pass has loaded the home,
    // and when a route change, the return to the screen, an announcement of the server or a refresh cuts the wait
    // short; after a pass a refresh ended, the next starts at once.
    private suspend fun waitToRetry(attempt: Int, ended: RunningPass?, signIn: SignIn): Int {
        state.connection.value = if (state.routes.value.isEmpty) Connection.Offline else Connection.Reconnecting
        if (isRefreshing) {
            isRefreshing = false
            return 0
        }
        val count = if (ended?.run { pass.loaded.isCompleted } == true) 1 else attempt + 1
        val base = RETRY_DELAYS[(count - 1).coerceIn(minimumValue = 0, maximumValue = RETRY_DELAYS.lastIndex)]
        val jitter = Random.nextDouble(from = 1 - JITTER, until = 1 + JITTER)
        val cue = withTimeoutOrNull(base * jitter) { state.retryCue(signIn) }
        return if (cue == null) count else 0
    }

    // Tries each candidate in order and starts serving the first that signs in.
    private suspend fun firstSignedIn(scope: CoroutineScope, signIn: SignIn): RunningPass? {
        state.connection.value = Connection.Reconnecting
        val (all, found) = candidatesAfterDiscovery(signIn)
        for (candidate in found) {
            val socket = authenticator.authenticate(candidate)
            if (socket != null) {
                return RunningPass.start(
                    scope = scope + serial,
                    state = state,
                    candidate = candidate,
                    socket = socket,
                    isWriting = true,
                )
            }
        }
        val refused = authenticator.refused.value
        val isEveryoneRefusing = all.isNotEmpty() && all.all { it.key in refused }
        val isAway = all.isEmpty() && signIn.isHomeOnly && state.routes.value.local == null
        state.homeOnlyAway.value = isEveryoneRefusing || isAway
        return null
    }

    // Serves [running] until it ends, or until a home address has taken over; returns that one, or null.
    private suspend fun follow(scope: CoroutineScope, running: RunningPass): RunningPass? {
        active = running.candidate
        servingPass.value = running.pass
        state.activeAddress.value = ActiveAddress(running.candidate.address, running.candidate.isInternal)
        state.homeOnlyAway.value = false
        var next: RunningPass? = null
        try {
            next =
                coroutineScope {
                    val outcome = CompletableDeferred<RunningPass?>()
                    launch {
                        running.join()
                        outcome.complete(null)
                    }
                    launch {
                        state.awaitRouteLost(running.candidate)
                        outcome.complete(null)
                    }
                    launch {
                        state.refreshes.first()
                        isRefreshing = true
                        outcome.complete(null)
                    }
                    if (!running.candidate.isInternal) launch { outcome.complete(comeHome(scope, running.candidate)) }
                    outcome.await().also { coroutineContext.cancelChildren() }
                }
        } finally {
            running.end(state)
            servingPass.value = next?.pass
            if (next == null) {
                active = null
                state.activeAddress.value = null
            }
        }
        next?.run { pass.writing.complete(Unit) }
        return next
    }

    // Coming home while connected from away: open the home socket, sign it in and load the home on it while the
    // socket away keeps serving, and only then switch, so the connection never leaves Connected. A home address
    // that fails is not tried again until the routes change, and the socket away stays.
    private suspend fun comeHome(scope: CoroutineScope, away: AddressCandidate): RunningPass {
        while (true) {
            val home = state.awaitHomeCandidate(away = away, refused = authenticator.refused, failed = failedAtHome)
            val socket = authenticator.authenticate(home)
            val next =
                socket?.let { signedIn ->
                    RunningPass.start(
                        scope = scope + serial,
                        state = state,
                        candidate = home,
                        socket = signedIn,
                        isWriting = false,
                    )
                }
            var isTakingOver = false
            try {
                isTakingOver = next?.hasLoaded() == true
            } finally {
                if (!isTakingOver) next?.end(state)
            }
            if (next != null && isTakingOver) return next
            failedAtHome.update { it + home.key }
        }
    }

    // While the server may still announce itself on the local route, wait for it, up to the discovery window.
    // Returns every candidate, and those not refused.
    private suspend fun candidatesAfterDiscovery(signIn: SignIn): Pair<List<AddressCandidate>, List<AddressCandidate>> {
        var all = emptyList<AddressCandidate>()
        var isWindowOver = false
        while (all.isEmpty() && !isWindowOver) {
            isWindowOver = isDiscoveryWindowOver
            all =
                candidates(
                    signIn = signIn,
                    routes = state.routes.value,
                    announcements = state.announcements.value,
                    localNetworkAllowed = state.localNetworkAllowed.value,
                    discoveryWindowOver = isWindowOver,
                )
            if (all.isEmpty() && !isWindowOver) {
                withTimeoutOrNull(DISCOVERY_WINDOW - localSince.elapsedNow()) {
                    state.announcements.first { announcements -> announcements.any { it.isOf(signIn.server) } }
                }
            }
        }
        val refused = authenticator.refused.value
        return all to all.filter { it.key !in refused }
    }
}

/**
 * Whether discovery should run: on screen and with the permission, while a local route exists and the connection is
 * not Connected, and for a while after a local route appears or changes (sign-in S3). That while counts from the later
 * of the change and the return to the screen, so a phone that came home with the app in the background still looks.
 */
@OptIn(ExperimentalCoroutinesApi::class) // transformLatest
internal fun ClientState.discoveryDue(): Flow<Boolean> {
    val localRouteNew =
        combine(flow = routes.map { it.local?.id }.distinctUntilChanged(), flow2 = started, transform = ::Pair)
            .distinctUntilChanged()
            .transformLatest { (local, isStarted) ->
                if (local != null && isStarted) {
                    emit(true)
                    delay(DISCOVERY_AFTER_ROUTE)
                }
                emit(false)
            }
    return combine(
        flow = started,
        flow2 = localNetworkAllowed,
        flow3 = routes,
        flow4 = connection,
        flow5 = localRouteNew,
    ) { isStarted, isAllowed, current, link, isNew ->
        isStarted && isAllowed && current.local != null && (link != Connection.Connected || isNew)
    }.distinctUntilChanged()
}

private suspend fun ClientState.awaitRouteLost(candidate: AddressCandidate) {
    routes.first { it.local?.id != candidate.route.id && it.internet?.id != candidate.route.id }
}

// Returns when a route changes, the app returns to the screen, discovery sees the server, or a refresh asks.
private suspend fun ClientState.retryCue(signIn: SignIn) {
    val routeChanged = routes.drop(1).map { }
    val onScreen =
        started
            .drop(1)
            .filter { it }
            .map { }
    val seen =
        announcements
            .drop(1)
            .filter { list -> list.any { it.isOf(signIn.server) } }
            .map { }
    merge(routeChanged, onScreen, seen, refreshes).first()
}

// The home address the candidates would try first, once the server announces itself on the local route; never
// [away], a refused one or one that failed to take over.
private suspend fun ClientState.awaitHomeCandidate(
    away: AddressCandidate,
    refused: StateFlow<Set<Pair<Address, Long>>>,
    failed: StateFlow<Set<Pair<Address, Long>>>,
): AddressCandidate =
    combine(
        flow = announcements,
        flow2 = routes,
        flow3 = localNetworkAllowed,
        flow4 = refused,
        flow5 = failed,
    ) { announced, current, isAllowed, no, tried ->
        val local = current.local
        val first =
            signIn.value?.let { signIn ->
                val isHomeSeen = local != null && announced.any { it.isOn(local) && it.isOf(signIn.server) }
                val ranked =
                    if (isHomeSeen) {
                        candidates(
                            signIn = signIn,
                            routes = current,
                            announcements = announced,
                            localNetworkAllowed = isAllowed,
                            discoveryWindowOver = true,
                        )
                    } else {
                        emptyList()
                    }
                ranked.firstOrNull { it.key !in no }
            }
        first?.takeIf { it.isInternal && it.route.id == local?.id && it.key !in tried && it != away }
    }.filterNotNull().first()

/** The address and route pair a refusal is recorded for. */
internal val AddressCandidate.key: Pair<Address, Long> get() = address to route.id

private val Routes.isEmpty: Boolean get() = local == null && internet == null

// An entered server is known by an address until it is seen announcing its id.
private fun Announcement.describes(server: Server): Boolean {
    val addresses = listOfNotNull(server.internalAddress) + server.externalAddresses
    val announced = listOfNotNull(text("internal_url"), text("external_url")).mapNotNull(Address::fromUrl)
    val isHostInUse = hostAddresses.any { addressOf(it) == server.internalAddress }
    return server.id == null && (isHostInUse || announced.any { it in addresses })
}

private val BACKGROUND_GRACE = 5.seconds
private val DISCOVERY_WINDOW = 3.seconds
private val DISCOVERY_AFTER_ROUTE = 10.seconds
private val RETRY_DELAYS: List<Duration> = listOf(1, 2, 4, 8, 16, 30).map { it.seconds }
private const val JITTER = 0.2
