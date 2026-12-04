package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.seconds

/** What the client's parts share: the phone's inputs, the client's state, and the one writer of the home. */
internal class ClientState(
    val routes: StateFlow<Routes>,
    val announcements: StateFlow<List<Announcement>>,
    val localNetworkAllowed: StateFlow<Boolean>,
    val started: StateFlow<Boolean>,
    private val errorDuration: Duration,
    val scope: CoroutineScope,
) {
    val home = MutableStateFlow<Home?>(null)
    val connection = MutableStateFlow(Connection.Reconnecting)
    val signIn = MutableStateFlow<SignIn?>(null)
    val revocations = MutableStateFlow<List<Revocation>>(emptyList())
    val activeAddress = MutableStateFlow<ActiveAddress?>(null)
    val homeOnlyAway = MutableStateFlow(false)

    /** Asks the connection to load the home afresh, as a pull on the home screen does. */
    val refreshes = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    /** The socket the sign-in opened, signed in and waiting for the loop to serve it first. */
    val firstSocket = AtomicReference<Pair<AddressCandidate, Socket>?>(null)
    val http: OkHttpClient =
        OkHttpClient
            .Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

    // What a pass loaded for a sign-in forgotten since it started is never applied.
    private val forgotten = AtomicInteger()

    /** The sign-in a pass starts for; it passes this to [update], [loaded] and [learn]. */
    val generation: Int get() = forgotten.get()

    /** True from a sign-in until the prior has been asked for once. */
    val isPriorDue = AtomicBoolean(false)

    /** Signals that a held command may be writable. */
    val wake = Channel<Unit>(Channel.CONFLATED)

    /**
     * Applies [input] to the home and arms the expiry of each new command error, and the time a control that newly
     * follows a call has to arrive. Returns the new home. An
     * input of a pass for a forgotten sign-in ([generation] no longer current) changes nothing, and no home is
     * created while signed out.
     */
    fun update(input: HomeInput, generation: Int? = null): Home? {
        var before: Home? = null
        val after =
            home.updateAndGet { current ->
                before = current
                val isStale = generation != null && generation != forgotten.get()
                val isNew = input is HomeInput.Loaded && signIn.value != null
                if (isStale) current else (current ?: Home().takeIf { isNew })?.apply(input)
            }
        val earlier = before?.run { commands.errors }.orEmpty()
        for ((control, error) in after?.run { commands.errors }.orEmpty()) {
            if (earlier[control] != error) after(errorDuration, HomeInput.ErrorExpired(control, error.key))
        }
        val following = before?.run { commands.following() }.orEmpty()
        for (key in after?.run { commands.following() }.orEmpty()) {
            if (key !in following) after(SETTLE, HomeInput.Settled(key))
        }
        return after
    }

    fun after(delay: Duration, input: HomeInput) {
        scope.launch {
            delay(delay)
            update(input)
            wake.trySend(Unit)
        }
    }

    fun loaded(isRunning: Boolean, generation: Int) {
        if (generation != forgotten.get()) return
        connection.value = if (isRunning) Connection.Connected else Connection.Starting
    }

    /** What the server says about itself after each `auth_ok`. */
    fun learn(config: JsonObject, urls: NetworkUrlJson?, generation: Int) {
        if (generation != forgotten.get()) return
        val (internal, external) = urls?.toAddresses() ?: Pair(null, null)
        val homeName = config.toConfig().locationName
        val isLocalOnly = isLocalOnly(config)
        signIn.update { current ->
            current?.let { signIn ->
                val server = signIn.server
                val learned =
                    server.copy(
                        homeName = homeName.ifEmpty { server.homeName },
                        internalAddress = server.internalAddress ?: internal,
                        externalAddresses = external ?: server.externalAddresses,
                    )
                val now = System.currentTimeMillis()
                val isUnchanged = learned == server && signIn.isLocalOnly == isLocalOnly
                val isRecent = now - signIn.lastUsedAt < LAST_USED_PRECISION.inWholeMilliseconds
                if (isUnchanged && isRecent) {
                    signIn
                } else {
                    signIn.copy(
                        server = learned,
                        isLocalOnly = isLocalOnly,
                        lastUsedAt = now,
                    )
                }
            }
        }
    }

    /** The server is gone for this phone: forget it and its home. */
    fun forget() {
        forgotten.incrementAndGet()
        isPriorDue.set(false)
        signIn.value = null
        home.value = null
        activeAddress.value = null
        homeOnlyAway.value = false
        firstSocket.getAndSet(null)?.run { second.close() }
    }
}

// lastUsedAt only decides when a stored revocation lapses, so a day is precise enough and spares a write per
// connection.
private val LAST_USED_PRECISION = 1.days

// How long a lamp that follows a call may take to arrive at what was set: the fade of a bulb, or of a Zigbee lamp that
// works through the values a finger set on its way.
private val SETTLE = 2.seconds
