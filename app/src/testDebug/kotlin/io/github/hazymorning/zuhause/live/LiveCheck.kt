package io.github.hazymorning.zuhause.live

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Looper
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.Encryption
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.SignIn
import io.github.hazymorning.zuhause.haclient.signedInClient
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.signInStoreIn
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowNetwork
import org.robolectric.shadows.ShadowNetworkCapabilities
import java.io.File
import java.time.Instant
import javax.net.SocketFactory
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource
import kotlin.time.toJavaDuration

/**
 * Runs the app core against a live instance as a phone on the home Wi-Fi would: signs in through the stand-in, builds
 * [App] on the stored sign-in, waits for the live home and its layout, sends one command and watches it reconcile,
 * then builds a second [App] from the same files with the network off and measures how long the layout takes. It
 * prints what it measured and asserts nothing; run it with `./gradlew :app:liveCheck`, which check never runs.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@Config(application = Application::class, shadows = [ResolvingNetwork::class])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class LiveCheck(private val instance: Instance) {
    private val base = RuntimeEnvironment.getApplication()
    private val connectivity = shadowOf(base.getSystemService(ConnectivityManager::class.java))
    private val wifi = ShadowNetwork.newInstance(WIFI_NET_ID)
    private val wifiCapabilities = ShadowNetworkCapabilities.newInstance()
    private val homeFile = File(base.filesDir, "home.json")
    private val signInFile = File(base.noBackupFilesDir, "sign_in.json")
    private val revocationFile = File(base.noBackupFilesDir, "revocations.json")

    @Test
    fun check() {
        KeystoreStandIn.install()
        shadowOf(base).grantPermissions(Manifest.permission.ACCESS_LOCAL_NETWORK)
        shadowOf(wifi).setSocketFactory(SocketFactory.getDefault())
        shadowOf(wifiCapabilities).addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        report("== ${instance.name.lowercase()} (${instance.address})")
        storeSignIn(signIn())
        val live = liveRun()
        coldStart(live)
    }

    // The stand-in signs in as the instance's owner through Home Assistant's own login flow; only its sign-in is
    // kept, stored as the app stores one.
    @Suppress("InjectDispatcher") // The stand-in's own scope.
    private fun signIn(): SignIn {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
        try {
            val client =
                runBlocking {
                    signedInClient(address = instance.address, username = USERNAME, password = PASSWORD, scope = scope)
                }
            return checkNotNull(client.signIn.value)
        } finally {
            scope.cancel()
        }
    }

    private fun storeSignIn(signIn: SignIn) {
        runBlocking { signInStoreIn(base.noBackupFilesDir, Encryption()).write(signIn) }
        report("sign-in stored, encrypted: ${signInFile.length()} bytes")
    }

    private fun liveRun(): HomeLayout {
        val start = TimeSource.Monotonic.markNow()
        val app = newApp()
        awaitMain("restored") { app.state.value.isRestored }
        report("restored without a last known state: ${start.elapsedNow().inWholeMilliseconds} ms")
        app.start()
        setWifi(isOn = true)
        awaitMain("the live layout", CONNECT_TIMEOUT) {
            app.state.value.connection == Connection.Connected && app.state.value.layout != null
        }
        report("connected with a layout: ${start.elapsedNow().inWholeMilliseconds} ms")
        describe(checkNotNull(app.state.value.layout), app.home)
        sendOne(app)
        val pictures = app.home.rooms.count { it.image != null }
        awaitMain("the room pictures", CONNECT_TIMEOUT) { app.roomPictures.stored.value.size >= pictures }
        report("room pictures stored for $pictures area pictures: ${start.elapsedNow().inWholeMilliseconds} ms")
        app.stop()
        awaitMain("home.json") { homeFile.exists() }
        idle(BACKGROUND_GRACE)
        setWifi(isOn = false)
        idle(BACKGROUND_GRACE)
        val offline = app.state.value
        report(
            "wifi lost: connection ${offline.connection}, notice ${offline.isNoticeShown}, " +
                "layout kept ${offline.layout != null}, as of ${offline.lastKnownAt.asTime}",
        )
        report("stopped; files: ${listOf(homeFile, signInFile).joinToString { "${it.name} ${it.length()} bytes" }}")
        return checkNotNull(offline.layout)
    }

    private fun coldStart(live: HomeLayout) {
        val start = TimeSource.Monotonic.markNow()
        val app = newApp()
        awaitMain("a layout from the stored files") { app.state.value.layout != null }
        val elapsed = start.elapsedNow()
        val state = app.state.value
        val layout = checkNotNull(state.layout)
        report("== cold start, network off")
        report("App.onCreate to a layout: ${elapsed.inWholeMilliseconds} ms; restored ${state.isRestored}")
        report("connection ${state.connection}, signed in ${state.isSignedIn}, as of ${state.lastKnownAt.asTime}")
        report("same rooms as live: ${layout.rooms.map { it.id } == live.rooms.map { it.id }}")
        report("room pictures before the first frame: ${app.roomPictures.stored.value.size}")
        report("favourites after the cold start's re-rank: ${layout.favourites.joinToString { it.label }}")
        app.start()
        setWifi(isOn = true)
        val reconnect = TimeSource.Monotonic.markNow()
        awaitMain("the reconnection", CONNECT_TIMEOUT) { app.state.value.connection == Connection.Connected }
        report("network on to connected: ${reconnect.elapsedNow().inWholeMilliseconds} ms")
        app.signOut()
        val signOut = TimeSource.Monotonic.markNow()
        awaitMain("the revocation", CONNECT_TIMEOUT) { !signInFile.exists() && !revocationFile.exists() }
        report("signed out, revoked, both sign-in files gone: ${signOut.elapsedNow().inWholeMilliseconds} ms")
        report("home.json after sign-out: ${homeFile.exists()}")
    }

    // Turns the first light of the layout over, then back without counting a use.
    private fun sendOne(app: App) {
        val usesBefore = app.state.value.use.totalUses
        val card = checkNotNull(app.state.value.layout).allCards().first { app.lightIsOn(it) != null }
        val control = card.mainControl
        val wasOn = app.lightIsOn(card) == true
        val command = if (wasOn) Command.TurnOff(listOf(control)) else Command.TurnOn(listOf(control))
        val start = TimeSource.Monotonic.markNow()
        app.send(command = command, subjects = listOfNotNull(LayoutKey.Card(card.key), card.room?.let(LayoutKey::Room)))
        val sentAfter = start.elapsedNow()
        report(
            "sent ${command.name} to ${control.value}: shown ${app.lightIsOn(card).onOff}, " +
                "pending ${control in app.home.pending}, after ${sentAfter.inWholeMicroseconds} us",
        )
        awaitMain("the reconciliation", CONNECT_TIMEOUT) { control !in app.home.pending }
        report(
            "reconciled after ${start.elapsedNow().inWholeMilliseconds} ms: reported ${app.lightIsOn(card).onOff}, " +
                "error ${app.home.errors[control] ?: "none"}; uses $usesBefore -> ${app.state.value.use.totalUses}",
        )
        val back = if (wasOn) Command.TurnOn(listOf(control)) else Command.TurnOff(listOf(control))
        app.send(command = back, subjects = emptyList(), isUse = false)
        awaitMain("the light back", CONNECT_TIMEOUT) { control !in app.home.pending }
    }

    // A fresh application object on the same files, as after process death.
    private fun newApp(): App {
        val app = App()
        ContextWrapper::class.java
            .getDeclaredMethod("attachBaseContext", Context::class.java)
            .apply { isAccessible = true }
            .invoke(app, base)
        app.onCreate()
        return app
    }

    // Tells every route callback the apps registered that the home Wi-Fi came or went.
    private fun setWifi(isOn: Boolean) {
        idle(Duration.ZERO)
        for (callback in connectivity.networkCallbacks) {
            if (isOn) {
                callback.onAvailable(wifi)
                callback.onCapabilitiesChanged(wifi, wifiCapabilities)
            } else {
                callback.onLost(wifi)
            }
        }
    }

    enum class Instance(val address: String) {
        Tidy(address = "http://127.0.0.1:8123"),
        Grown(address = "http://127.0.0.1:8124"),
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun instances(): List<Array<Any>> = Instance.entries.map { arrayOf(it) }
    }
}

private fun describe(layout: HomeLayout, home: Home) {
    val weather = layout.weather?.value ?: "none"
    report("home '${home.name}' (${home.language}): ${home.rooms.size} server rooms, ${home.controls.size} controls")
    report("layout: ${layout.rooms.size} rooms, ${layout.allCards().size} cards, weather $weather")
    report("favourites: ${layout.favourites.joinToString { it.label }}")
    for (room in layout.rooms) {
        val groups = room.groups.map { group -> group to group.cards.filter { it.isShown } }.filter { it.second.any() }
        val hidden = if (room.isHidden) " (hidden)" else ""
        report("  ${room.name ?: "More"}$hidden: ${groups.size} groups, ${groups.sumOf { it.second.size }} cards shown")
        for ((group, cards) in groups) {
            val heading = group.name ?: group.topic?.name ?: "-"
            report("    $heading: ${cards.joinToString { "${it.label} [${it.size}]" }}")
        }
    }
}

private val App.home: Home get() = checkNotNull(state.value.home)

private fun App.lightIsOn(card: CardLayout): Boolean? = (home.states[card.mainControl] as? ControlState.Light)?.isOn

private val CardLayout.isShown: Boolean get() = !isHidden && leftOut == null

private val CardLayout.label: String get() = name ?: generatedName ?: "(${cardType.name})"

private fun HomeLayout.allCards(): List<CardLayout> = rooms.flatMap { room -> room.groups.flatMap { it.cards } }

private val Boolean?.onOff: String get() = if (this == true) "on" else "off"

private val Command.name: String get() = if (this is Command.TurnOn) "TurnOn" else "TurnOff"

private val Long?.asTime: String get() = this?.let { Instant.ofEpochMilli(it).toString() } ?: "never"

// Runs the main looper, its clock kept with the real one, until [condition] holds.
internal fun awaitMain(what: String, timeout: Duration = WAIT_TIMEOUT, condition: () -> Boolean) {
    val start = TimeSource.Monotonic.markNow()
    var last = start
    while (!condition()) {
        check(start.elapsedNow() < timeout) { "No $what within $timeout" }
        Thread.sleep(LOOP_MILLIS)
        val now = TimeSource.Monotonic.markNow()
        shadowOf(Looper.getMainLooper()).idleFor((now - last).toJavaDuration())
        last = now
    }
}

internal fun idle(duration: Duration) {
    val start = TimeSource.Monotonic.markNow()
    awaitMain("nothing", duration + WAIT_TIMEOUT) { start.elapsedNow() >= duration }
}

internal fun report(line: String) = System.out.println(line)

private const val USERNAME = "owner"
private const val PASSWORD = "owner-test-password"
private const val WIFI_NET_ID = 100
private const val LOOP_MILLIS = 1L
private val WAIT_TIMEOUT = 10.seconds
private val CONNECT_TIMEOUT = 60.seconds

// The client closes its socket this long after the app stops (BACKGROUND_GRACE in :ha-client), plus a second.
private val BACKGROUND_GRACE = 6.seconds
