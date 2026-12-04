package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.TokenJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.net.Inet4Address
import java.net.InetAddress
import java.net.UnknownHostException
import java.util.concurrent.atomic.AtomicLong
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/**
 * The one link to the server: it signs in, keeps one WebSocket while the app is in use, and holds the live
 * [home]. Commands are sent with [send] and show their expectation at once.
 *
 * [routes], [announcements] and [localNetworkAllowed] come from the phone; [isStarted] is true while the app is
 * on screen. [errorDuration] is how long a command error shows. [scope] runs everything for the life of the process.
 */
@Suppress("LongParameterList") // Each is an input from the phone or the app.
public class HomeAssistantClient(
    lastKnown: HomeRecord?,
    routes: StateFlow<Routes>,
    announcements: StateFlow<List<Announcement>>,
    localNetworkAllowed: StateFlow<Boolean>,
    isStarted: StateFlow<Boolean>,
    private val packageName: String,
    errorDuration: Duration,
    scope: CoroutineScope,
) {
    private val state =
        ClientState(
            routes = routes,
            announcements = announcements,
            localNetworkAllowed = localNetworkAllowed,
            started = isStarted,
            errorDuration = errorDuration,
            scope = scope,
        )
    private val authenticator = Authenticator(state)
    internal val loop = ConnectionLoop(state, authenticator)
    private val keys = AtomicLong()
    private val revoking = Mutex()

    /** Null only with no last known state and no load yet, or when signed out. */
    public val home: StateFlow<Home?> = state.home.asStateFlow()
    public val connection: StateFlow<Connection> = state.connection.asStateFlow()

    /** The sign-in to store; null means signed out. */
    public val signIn: StateFlow<SignIn?> = state.signIn.asStateFlow()

    /** The revocations to store until they reach the server. */
    public val revocations: StateFlow<List<Revocation>> = state.revocations.asStateFlow()
    public val activeAddress: StateFlow<ActiveAddress?> = state.activeAddress.asStateFlow()

    /**
     * True while the connection cannot come up because the sign-in works only at home: it is home-only and the
     * phone is away, or every address refused the refresh token. The notice then says so.
     */
    public val homeOnlyAway: StateFlow<Boolean> = state.homeOnlyAway.asStateFlow()

    /** True while the phone should run discovery and pass on what it finds as the announcements. */
    public val discoveryDue: StateFlow<Boolean> = state.discoveryDue().stateIn(scope, SharingStarted.Eagerly, false)

    /** The servers discovery sees, one per server id. */
    public val servers: StateFlow<List<Server>> =
        announcements
            .map { list -> list.mapNotNull { it.toServer() }.distinctBy { it.id } }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

    init {
        state.home.value = lastKnown?.toHome()
        scope.launch { loop.run() }
        scope.launch { loop.followRoutes { retryRevocations() } }
        scope.launch { loop.followAnnouncements { retryRevocations() } }
        scope.launch {
            announcements.collect { announced ->
                val ids = state.revocations.value.mapNotNull { it.serverId?.value }
                if (announced.any { it.text("uuid") in ids }) retryRevocations()
            }
        }
    }

    /**
     * Loads the home afresh, as a pull on the home screen asks: the connection signs in again and loads all of it anew,
     * or, while it waits to try again, tries at once. Returns once the home has loaded, or after [REFRESH_LONGEST].
     */
    public suspend fun refresh() {
        withTimeoutOrNull(REFRESH_LONGEST) {
            coroutineScope {
                val loaded =
                    async(start = CoroutineStart.UNDISPATCHED) {
                        state.connection.first { it != Connection.Connected }
                        state.connection.first { it == Connection.Connected }
                    }
                state.refreshes.emit(Unit)
                loaded.await()
            }
        }
    }

    /** Shows the command's expectation at once, and writes it when the socket is ready. */
    public fun send(command: Command) {
        val calls = command.toCalls(firstKey = keys.getAndAdd(command.controls.size.toLong()))
        val isOffline = connection.value == Connection.Offline
        state.update(HomeInput.Sent(calls, isOffline, at = System.currentTimeMillis()))
        if (!isOffline) {
            for (call in calls) state.after(HOLD, HomeInput.HoldOver(call.key))
            state.wake.trySend(Unit)
        }
    }

    /** The home to store as the last known state: reported states only, never pending expectations. */
    public fun lastKnown(): HomeRecord? = home.value?.toRecord(savedAt = System.currentTimeMillis())

    /**
     * Restores what was stored. The client connects by itself once there is a sign-in; without one, the last known
     * home goes too, since it belongs to a server this phone is no longer signed in to.
     */
    public fun restore(signIn: SignIn?, revocations: List<Revocation>) {
        if (signIn == null) state.forget() else state.signIn.value = signIn
        state.revocations.value = revocations
        state.scope.launch { retryRevocations() }
    }

    /** The address check: asks every probe address at once and takes the best that is Home Assistant. */
    public suspend fun check(parsed: ParsedAddress.Valid): CheckResult =
        coroutineScope {
            val probes = parsed.probeOrder.map { address -> async { state.probe(address) } }
            val results = mutableListOf<CheckResult>()
            for (probe in probes) {
                if (results.none { it is CheckResult.HomeAssistant }) results += probe.await() else probe.cancel()
            }
            results.firstOrNull { it is CheckResult.HomeAssistant }
                ?: results.filterIsInstance<CheckResult.Failed>().minBy { CHECK_ERROR_ORDER.indexOf(it.error) }
        }

    /**
     * The sign-in page for a server discovery found. At home it opens on the server's own https address when that
     * name leads to the announced host, else on the announced address; away on the first external https address
     * that answers as Home Assistant within 10 s. Null when no address is reachable.
     */
    public suspend fun signInRequest(server: Server): SignInRequest? {
        val routes = state.routes.value
        val local = routes.local?.takeIf { state.localNetworkAllowed.value }
        val announcement = local?.let { route -> state.announcements.value.find { it.isOf(server) && it.isOn(route) } }
        val home = if (local != null && announcement != null) homeOrigin(announcement, local) else null
        val internet = routes.internet
        val isAway = home == null && internet != null
        val away = internet?.takeIf { isAway }?.let { state.firstAnswering(server.externalAddresses, it) }
        val origin = home ?: away ?: return null
        return SignInRequest.create(
            origin = origin,
            routeId = if (home != null) local?.id else internet?.id,
            bindsToHome = home != null,
            packageName = packageName,
            server = server,
        )
    }

    /**
     * The sign-in page for an entered address that passed [check]. An http name is looked up on its route right
     * now, and every address it leads to must be one plain http may go to; a `.local` name is replaced by its
     * private IPv4 address, so the page never looks it up itself. Null when that fails: the server was not found.
     */
    public suspend fun signInRequest(address: Address): SignInRequest? {
        val route = state.routes.value.routeFor(address) ?: return null
        val origin =
            if (address.isHttps) {
                address
            } else {
                val resolved = resolve(route, address.host)
                val isAllowed = resolved.isNotEmpty() && resolved.all { cleartextAllowed(it, route.kind) }
                val literal = resolved.firstOrNull { it is Inet4Address && it.isSiteLocalAddress }?.hostAddress
                when {
                    !isAllowed -> null
                    address.host.endsWith(".local") -> literal?.let { address.copy(host = it) }
                    else -> address
                }
            }
        return origin?.let { checked ->
            SignInRequest.create(
                origin = checked,
                routeId = route.id,
                bindsToHome = address.isLocal,
                packageName = packageName,
                server = null,
            )
        }
    }

    /**
     * Exchanges the code (once: any attempt uses it up), signs a socket in on the same address and reads the
     * server's name and addresses there, then waits for the first complete home on that socket. Returns the error
     * to show, or null when signed in.
     */
    public suspend fun completeSignIn(request: SignInRequest, code: RedirectMatch.Code): SignInError? {
        val form =
            mapOf(
                "grant_type" to "authorization_code",
                "code" to code.code,
                "client_id" to request.clientId,
                "code_verifier" to request.verifier,
            )
        val route = state.routes.value.routeFor(request.origin)
        val exchange = route?.let { state.http.routed(it, request.origin, EXCHANGE_TIMEOUT) }
        val answer = exchange?.requestTokens(request.origin, form)
        val tokens = answer?.tokens
        val refreshToken = tokens?.refreshToken
        val error =
            when {
                route == null || answer?.status == null -> SignInError.NotFound
                tokens == null || refreshToken == null -> SignInError.Refused
                else -> state.signInFirst(request, route, tokens to refreshToken)
            }
        if (error == null) home.first { it?.isRunning == true }
        return error
    }

    /** Forgets the server at once and revokes the tokens in the background, now or later. */
    public fun signOut() {
        val signIn = state.signIn.value ?: return
        val revocation =
            Revocation(
                refreshToken = signIn.refreshToken,
                clientId = signIn.clientId,
                internalAddress = signIn.server.internalAddress,
                externalAddresses = signIn.server.externalAddresses,
                lastUsedAt = signIn.lastUsedAt,
                serverId = signIn.server.id,
                isHomeOnly = signIn.isHomeOnly,
            )
        state.revocations.update { it + revocation }
        state.forget()
        state.scope.launch { retryRevocations() }
    }

    /** An image the server serves, such as a room's [Room.image]; null when it cannot be fetched now. */
    public suspend fun image(path: String): ByteArray? {
        val candidate = loop.active ?: return null
        return authenticator.withAccessToken(candidate) { http, accessToken ->
            http.image(candidate.address, path, accessToken)
        }
    }

    /** A camera's current still. */
    public suspend fun still(control: ControlId): ByteArray? = image("/api/camera_proxy/${control.value}")

    /** Puts [jpeg] into the server's image store: its id, or null when it was not taken. */
    internal suspend fun upload(jpeg: ByteArray): String? {
        val candidate = loop.active ?: return null
        return authenticator.withAccessToken(candidate) { http, accessToken ->
            http.upload(candidate.address, jpeg, accessToken)
        }
    }

    // Tries each revocation once, after the server has had its time to announce itself, so that its home address
    // is proven before the refresh token goes there; a revocation 90 days past its last use has lapsed on the server
    // too.
    private suspend fun retryRevocations() {
        revoking.withLock {
            loop.awaitDiscoveryWindow()
            val lapsedBefore = System.currentTimeMillis() - REVOCATION_LIFETIME.inWholeMilliseconds
            val (due, lapsed) = state.revocations.value.partition { it.lastUsedAt > lapsedBefore }
            val done = lapsed + due.filter { state.revoke(it) }
            state.revocations.update { current -> current - done.toSet() }
        }
    }
}

private suspend fun ClientState.probe(address: Address): CheckResult {
    val route = routes.value.routeFor(address)
    return when {
        route == null -> CheckResult.Failed(SignInError.NotFound)
        address.isLocal && !localNetworkAllowed.value -> CheckResult.Failed(SignInError.NeedsLocalNetwork)
        else -> http.routed(route, address, route.timeout).checkProviders(address)
    }
}

// In the order a connection would try the addresses, so the refresh token goes over cleartext only to a proven or
// assumed home address, never to whatever holds the home IP on a foreign network.
private suspend fun ClientState.revoke(revocation: Revocation): Boolean =
    candidates(
        server = revocation.server,
        isHomeOnly = revocation.isHomeOnly,
        routes = routes.value,
        announcements = announcements.value,
        localNetworkAllowed = localNetworkAllowed.value,
        discoveryWindowOver = true,
    ).any { candidate ->
        val client = http.routed(candidate.route, candidate.address, REVOKE_TIMEOUT)
        client.revoke(candidate.address, revocation.refreshToken)
    }

// Local hosts go on the local route, else a VPN; others on the internet route.
private fun Routes.routeFor(address: Address): Route? =
    if (address.isLocal) local ?: internet?.takeIf { it.kind == RouteKind.Vpn } else internet

// The server's own https address when its name leads to the announced host on this route, else the announced
// private address over http.
private suspend fun homeOrigin(announcement: Announcement, local: Route): Address? {
    val https = announcement.toServer()?.internalAddress?.takeIf { it.isHttps }
    val isHttpsHome = https != null && resolve(local, https.host).any { it in announcement.hostAddresses }
    return if (isHttpsHome) https else announcement.literalAddress()
}

private suspend fun ClientState.firstAnswering(addresses: List<Address>, internet: Route): Address? =
    addresses.filter { it.isHttps }.firstOrNull { address ->
        val client = http.routed(internet, address, AWAY_CHECK_TIMEOUT)
        withTimeoutOrNull(AWAY_CHECK_TIMEOUT) { client.checkProviders(address) } is CheckResult.HomeAssistant
    }

@Suppress("InjectDispatcher") // A name lookup blocks; :app passes only its scope.
private suspend fun resolve(route: Route, host: String): List<InetAddress> =
    withContext(Dispatchers.IO) {
        try {
            route.resolve(host)
        } catch (_: UnknownHostException) {
            emptyList()
        }
    }

// Signs a socket in on the address the sign-in used and reads the server's name and addresses there, and only then
// emits the sign-in, with that socket waiting for the loop.
private suspend fun ClientState.signInFirst(
    request: SignInRequest,
    route: Route,
    exchanged: Pair<TokenJson, String>,
): SignInError? {
    val (tokens, refreshToken) = exchanged
    val socket = Socket.open(http.routed(route, request.origin, route.timeout), request.origin, route.timeout)
    val answers = socket?.firstAnswers(tokens.accessToken, EXCHANGE_TIMEOUT)
    if (socket == null || answers == null) {
        socket?.close()
        return SignInError.NotFound
    }
    val now = System.currentTimeMillis()
    val isAnnounced = request.bindsToHome && request.server?.id != null
    val isProven = request.origin.isHttps || isAnnounced
    val candidate =
        AddressCandidate(
            address = request.origin,
            route = route,
            proof = if (isProven) AddressProof.Proven else AddressProof.Assumed,
            isInternal = request.bindsToHome,
        )
    firstSocket.getAndSet(candidate to socket)?.run { second.close() }
    isPriorDue.set(true)
    signIn.value =
        SignIn(
            server = request.firstServer(answers),
            clientId = request.clientId,
            method = tokens.haAuthProvider,
            isLocalOnly = isLocalOnly(answers.config),
            refreshToken = refreshToken,
            accessToken = tokens.accessToken,
            accessTokenExpiresAt = now + tokens.expiresIn.seconds.inWholeMilliseconds,
            lastUsedAt = now,
        )
    return null
}

// The server as the first socket describes it: its home name, and its addresses from `network/url`, keeping the
// address signed in on when the server names none of that kind.
private fun SignInRequest.firstServer(answers: FirstAnswers): Server {
    val base = server ?: origin.toServer()
    val (internal, external) = answers.urls?.toAddresses() ?: Pair(null, emptyList())
    val config = answers.config.toConfig()
    return base.copy(
        homeName = config.locationName.ifEmpty { base.homeName },
        internalAddress = base.internalAddress ?: internal,
        externalAddresses = external.ifEmpty { base.externalAddresses },
    )
}

private fun Address.toServer(): Server =
    Server(
        id = null,
        homeName = "",
        internalAddress = takeIf { isLocal },
        externalAddresses = listOfNotNull(takeUnless { isLocal }),
    )

private val HOLD = 5.seconds
private val EXCHANGE_TIMEOUT = 10.seconds
private val REVOKE_TIMEOUT = 5.seconds
private val AWAY_CHECK_TIMEOUT = 10.seconds
private val REVOCATION_LIFETIME = 90.days

// The longest a refresh holds its mark on screen while the home loads anew.
private val REFRESH_LONGEST = 10.seconds
private val CHECK_ERROR_ORDER =
    listOf(
        SignInError.NeedsLocalNetwork,
        SignInError.NotSetUp,
        SignInError.CertificateNotTrusted,
        SignInError.NotHomeAssistant,
        SignInError.NotFound,
    )
