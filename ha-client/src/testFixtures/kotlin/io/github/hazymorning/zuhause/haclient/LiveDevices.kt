package io.github.hazymorning.zuhause.haclient

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.net.URI
import java.time.Instant
import java.time.ZoneId
import kotlin.math.abs
import kotlin.time.TimeSource

/** Tidy's TV, speakers, calendar, thermostat and weather as the client maps them, and their commands followed. */
internal suspend fun checkDevices(client: HomeAssistantClient) {
    report("== media, calendar and climate of tidy")
    val home = checkNotNull(client.home.value)
    val tv = home.controls.getValue(TV)
    val remote = checkNotNull(tv.remote) { "no remote for ${TV.value}" }
    report("${TV.value}: ${listOf(tv.kind, tv.capabilities, home.media(TV))}")
    report("  keys ${remote.keys} through ${remote.control.value}")
    for (speaker in listOf(SPEAKER, KITCHEN)) {
        val picture = home.media(speaker).picture?.let { client.image(it)?.size }
        report("${speaker.value}: ${listOf(home.controls.getValue(speaker).kind, home.media(speaker))}")
        report("  picture of ${listOf(picture)} bytes")
    }
    val weather = checkNotNull(home.weather)
    val feels = listOf(weather.apparentTemperature, weather.humidity, weather.windSpeed, weather.windSpeedUnit)
    report("weather feels, humidity, wind: $feels; low and high ${listOf(weather.low, weather.high)}")
    report("next event today: ${listOf(home.nextEvent(Instant.now(), INSTANCE_ZONE))}")
    val thermostat = home.controls.getValue(THERMOSTAT)
    report("${THERMOSTAT.value}: modes ${thermostat.capabilities.climateModes}, ${home.climate()}")
    val light = home.controls.values.first { it.capabilities.canSetColourTemperature }
    val kelvin = light.capabilities.run { listOf(minColourTemperature, maxColourTemperature) }
    report("${light.id.value}: from and to kelvin $kelvin")
    client.follows(Command.SetVolume(listOf(TV), VOLUME)) { media(TV).volume?.let { abs(it - VOLUME) < STEP } == true }
    client.follows(Command.SetMuted(listOf(TV), isMuted = true)) { media(TV).isMuted == true }
    client.follows(Command.SetMuted(listOf(TV), isMuted = false)) { media(TV).isMuted == false }
    client.follows(Command.SelectSource(listOf(TV), "HDMI 2")) { media(TV).source == "HDMI 2" }
    client.follows(Command.SelectSource(listOf(TV), "Live TV")) { media(TV).source == "Live TV" }
    client.follows(Command.PressKey(remote, RemoteKey.Up)) { lastCommand(remote.control) == "up" }
    client.follows(Command.Join(SPEAKER, listOf(KITCHEN))) { KITCHEN in media(SPEAKER).group }
    client.follows(Command.Unjoin(listOf(KITCHEN))) { media(KITCHEN).group.isEmpty() }
    val title = home.media(SPEAKER).title
    client.follows(Command.SkipNext(listOf(SPEAKER))) { media(SPEAKER).title != title }
    client.follows(Command.SkipPrevious(listOf(SPEAKER))) { media(SPEAKER).title == title }
    client.follows(Command.SetClimateMode(listOf(THERMOSTAT), ClimateMode.Off)) { climate().mode == ClimateMode.Off }
    client.follows(Command.SetClimateMode(listOf(THERMOSTAT), ClimateMode.Heat)) { climate().mode == ClimateMode.Heat }
}

// Sends the command, waits until it is no longer pending, and checks that it ended without error as expected.
private suspend fun HomeAssistantClient.follows(command: Command, isFollowed: Home.() -> Boolean) {
    val start = TimeSource.Monotonic.markNow()
    send(command)
    val home = withTimeout(COMMAND_TIMEOUT) { home.first { it != null && command.controls.none(it.pending::contains) } }
    val errors = command.controls.mapNotNull { checkNotNull(home).errors[it] }
    val isDone = errors.isEmpty() && checkNotNull(home).isFollowed()
    val time = start.elapsedNow().inWholeMilliseconds
    report("${command.javaClass.simpleName}: followed $isDone after $time ms $errors")
    check(isDone) { "$command was not followed" }
}

private fun Home.media(control: ControlId): ControlState.Media = states.getValue(control) as ControlState.Media

private fun Home.climate(): ControlState.Climate = states.getValue(THERMOSTAT) as ControlState.Climate

// The client keeps no attributes of a remote, so the server is asked what the remote received last.
private fun lastCommand(remote: ControlId): String? {
    val directory = System.getenv("HOME_ASSISTANT_INSTANCES_DIR") ?: "/tmp/home-assistant-instances"
    val connection = URI("$TIDY/api/states/${remote.value}").toURL().openConnection()
    connection.setRequestProperty("Authorization", "Bearer ${File(directory, "tidy.access_token").readText().trim()}")
    val state = Json.parseToJsonElement(connection.getInputStream().use { it.reader().readText() }).jsonObject
    return state.getValue("attributes").jsonObject["last_command"]?.run { jsonPrimitive.contentOrNull }
}

private val TV = ControlId("media_player.living_room_tv")
private val SPEAKER = ControlId("media_player.living_room_speaker")
private val KITCHEN = ControlId("media_player.kitchen_speaker")
private val THERMOSTAT = ControlId("climate.living_room_thermostat")
private val INSTANCE_ZONE = ZoneId.of("Europe/Berlin")
private const val VOLUME = 0.3
private const val STEP = 0.02
