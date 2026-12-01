package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import kotlin.system.exitProcess
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlin.time.TimeSource

/**
 * Checks the client against the tidy and grown instances: sign-in, the first complete home, mapping, a light
 * toggled and its state confirmed, a forecast, tidy's TV, speakers, calendar and thermostat mapped and each of their
 * commands followed by the server, and a restart of tidy survived. Prints what it measured. Run with
 * `./gradlew :ha-client:liveCheck`; `check` never runs it.
 */
public fun main() {
    runBlocking {
        val tidy = checkInstance(name = "tidy", address = TIDY)
        checkDevices(tidy)
        checkRestart(tidy)
        tidy.signOut()
        val grown = checkInstance(name = "grown", address = GROWN)
        grown.signOut()
        // A revoke waits until the server had its time to announce itself, so that its address is proven first.
        withTimeoutOrNull(REVOKE_WAIT) {
            tidy.revocations.first { it.isEmpty() }
            grown.revocations.first { it.isEmpty() }
        }
        report("revocations left: ${tidy.revocations.value.size + grown.revocations.value.size}")
    }
    // OkHttp keeps its idle threads for a minute.
    exitProcess(0)
}

private suspend fun checkInstance(name: String, address: String): HomeAssistantClient {
    report("== $name ($address)")
    val signInStart = TimeSource.Monotonic.markNow()
    val signInScope = newScope()
    val signedIn = signedInClient(address = address, username = USERNAME, password = PASSWORD, scope = signInScope)
    val signIn = checkNotNull(signedIn.signIn.value)
    report("sign-in to first complete home: ${signInStart.elapsedNow().inWholeMilliseconds} ms")
    // As after process death: the stored sign-in, a new client, no last known state.
    signInScope.cancel()
    val connectStart = TimeSource.Monotonic.markNow()
    val client = machineClient(newScope())
    client.restore(signIn, emptyList())
    client.connection.first { it == Connection.Connected }
    report("connect to first complete home, cold: ${connectStart.elapsedNow().inWholeMilliseconds} ms")
    val home = checkNotNull(client.home.value)
    describe(home)
    toggle(client, home.firstLight())
    forecast(client)
    return client
}

private fun describe(home: Home) {
    val shown = home.controls.values.filter { !it.isAuxiliary }
    val kinds = home.states.values.map { it::class.simpleName.orEmpty() }
    val states = kinds.groupingBy { it }.eachCount()
    report("home '${home.name}' (${home.language}): ${home.levels.size} levels, ${home.rooms.size} rooms")
    report("${home.devices.size} devices, ${home.controls.size} controls (${shown.size} not auxiliary)")
    report("card types: ${shown.groupingBy { it.cardType }.eachCount().toSortedMap()}")
    report("states: ${states.toSortedMap()}")
    for (room in home.rooms.take(ROOMS_SHOWN)) {
        val devices = home.devices.filter { it.room == room.id }
        val level = home.levels.find { it.id == room.level }?.name ?: "-"
        report("  room '${room.name}' on '$level': ${devices.size} devices, such as ${devices.take(2).map { it.name }}")
    }
    report("prior: ${home.prior.map { it.value }}; weather controls: ${home.weatherControls.map { it.value }}")
}

private suspend fun toggle(client: HomeAssistantClient, light: ControlId) {
    val times = mutableListOf<Duration>()
    repeat(TOGGLES) {
        val isOn = client.lightIsOn(light)
        val start = TimeSource.Monotonic.markNow()
        client.send(if (isOn) Command.TurnOff(listOf(light)) else Command.TurnOn(listOf(light)))
        val shown = client.lightIsOn(light)
        val expectation = start.elapsedNow()
        withTimeout(COMMAND_TIMEOUT) { client.home.first { it != null && light !in it.pending } }
        val confirmed = start.elapsedNow()
        val error = client.home.value?.run { errors[light] } ?: "none"
        report(
            "${light.value} to ${!isOn}: shown $shown after ${expectation.inWholeMicroseconds} us, " +
                "reported ${client.lightIsOn(light)} after ${confirmed.inWholeMilliseconds} ms, error $error",
        )
        times += confirmed
    }
    report("command to state change, median of $TOGGLES: ${times.sorted()[TOGGLES / 2].inWholeMilliseconds} ms")
}

private fun HomeAssistantClient.lightIsOn(light: ControlId): Boolean {
    val state = home.value?.states.orEmpty()[light]
    return state is ControlState.Light && state.isOn
}

private suspend fun forecast(client: HomeAssistantClient) {
    val home = withTimeout(COMMAND_TIMEOUT) { client.home.first { it?.weather.hasForecast } }
    val weather = checkNotNull(checkNotNull(home).weather)
    val temperature = "${weather.temperature ?: "-"} ${weather.temperatureUnit.orEmpty()}"
    report("weather ${weather.control.value}: ${weather.condition ?: "-"}, $temperature")
    report("forecast: ${weather.daily.size} days, first ${weather.daily.first()}; ${weather.hourly.size} hours")
}

private val Weather?.hasForecast: Boolean get() = this != null && daily.isNotEmpty() && hourly.isNotEmpty()

private suspend fun checkRestart(client: HomeAssistantClient) {
    report("== restart of tidy")
    val before = checkNotNull(client.home.value)
    var fewestControls = before.controls.size
    val start = TimeSource.Monotonic.markNow()
    val watching = newScope()
    watching.launch { client.connection.collect { report("  ${start.elapsedNow().inWholeMilliseconds} ms: $it") } }
    watching.launch {
        client.home.collect { home -> fewestControls = minOf(a = fewestControls, b = home.controlCount) }
    }
    instances("stop", "tidy")
    client.connection.first { it == Connection.Reconnecting }
    instances("start", "tidy")
    withTimeout(RESTART_TIMEOUT) { client.connection.first { it == Connection.Connected } }
    watching.cancel()
    val after = checkNotNull(client.home.value)
    report("Connected again after ${start.elapsedNow().inWholeSeconds} s")
    report("rooms before ${before.rooms.size}, after ${after.rooms.size}")
    report("fewest controls while restarting: $fewestControls of ${after.controls.size}")
    toggle(client, before.firstLight())
}

private fun Home.firstLight(): ControlId {
    val light = controls.values.first { it.cardType == CardType.Light && !it.isAuxiliary }
    return light.id
}

private val Home?.controlCount: Int get() = this?.run { controls.size } ?: 0

private fun instances(vararg arguments: String) {
    val root = generateSequence(File("").absoluteFile) { it.parentFile }.first { File(it, INSTANCES).isFile }
    val process = ProcessBuilder(listOf("python3", INSTANCES) + arguments).directory(root).inheritIO().start()
    check(process.waitFor() == 0) { "instances.py ${arguments.joinToString(" ")} failed" }
}

@Suppress("InjectDispatcher") // A tool's own scope.
private fun newScope() = CoroutineScope(SupervisorJob() + Dispatchers.Default)

internal fun report(line: String) = System.out.println(line)

internal const val TIDY = "http://127.0.0.1:8123"
private const val GROWN = "http://127.0.0.1:8124"
private const val INSTANCES = "home-assistant-instances/instances.py"
private const val USERNAME = "owner"
private const val PASSWORD = "owner-test-password"
private const val TOGGLES = 5
private const val ROOMS_SHOWN = 4
internal val COMMAND_TIMEOUT = 15.seconds
private val RESTART_TIMEOUT = 3.minutes
private val REVOKE_WAIT = 10.seconds
