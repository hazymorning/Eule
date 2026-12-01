package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonObject
import okhttp3.OkHttpClient
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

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
    val http: OkHttpClient =
        OkHttpClient
            .Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

    /** Signals that a held command may be writable. */
    val wake = Channel<Unit>(Channel.CONFLATED)

    /** Applies [input] to the home and arms the expiry of each new command error (R11). Returns the new home. */
    fun update(input: HomeInput): Home? {
        var before: Home? = null
        val after =
            home.updateAndGet { current ->
                before = current
                (current ?: Home().takeIf { input is HomeInput.Loaded })?.apply(input)
            }
        val earlier = before?.run { commands.errors }.orEmpty()
        for ((control, error) in after?.run { commands.errors }.orEmpty()) {
            if (earlier[control] != error) after(errorDuration, HomeInput.ErrorExpired(control, error.key))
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

    fun loaded(isRunning: Boolean) {
        connection.value = if (isRunning) Connection.Connected else Connection.Starting
    }

    /** What the server says about itself after each `auth_ok` (S5.6 step 4, S9.5). */
    fun learn(config: JsonObject, urls: NetworkUrlJson?) {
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
        signIn.value = null
        home.value = null
        activeAddress.value = null
    }
}

// lastUsedAt only decides when a stored revocation lapses, so a day is precise enough and spares a write per
// connection.
private val LAST_USED_PRECISION = 1.days
