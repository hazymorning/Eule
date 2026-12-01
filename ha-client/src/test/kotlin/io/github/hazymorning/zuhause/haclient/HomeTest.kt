package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AuthInvalidMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthOkMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthRequiredMessage
import io.github.hazymorning.zuhause.haclient.protocol.CompressedStateJson
import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.ContextJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityChangesJson
import io.github.hazymorning.zuhause.haclient.protocol.EventMessage
import io.github.hazymorning.zuhause.haclient.protocol.ForecastEventJson
import io.github.hazymorning.zuhause.haclient.protocol.ResultMessage
import io.github.hazymorning.zuhause.haclient.protocol.ServerMessage
import io.github.hazymorning.zuhause.haclient.protocol.decodeFrame
import io.github.hazymorning.zuhause.haclient.protocol.expand
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.decodeFromJsonElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId
import kotlin.time.Duration.Companion.seconds

class HomeTest {
    @Test
    fun `recorded tidy instance maps to levels, rooms, devices and controls`() {
        val home = loaded()
        val counts = listOf(home.levels.size, home.rooms.size, home.devices.size, home.controls.size)
        assertEquals(listOf(3, 10, 61, 177), counts)
        val light = home.controls.getValue(CEILING)
        assertEquals(CardType.Light, light.cardType)
        assertTrue(light.capabilities.canSetBrightness && light.capabilities.canSetColourTemperature)
        assertEquals(RoomId("living_room"), home.devices.single { it.id == light.device }.room)
        assertEquals(ControlState.Light(isOn = false), home.states[CEILING])
        assertEquals(listOf(ControlId("weather.home_forecast")), home.weatherControls)
    }

    @Test
    fun `a command shows its expectation at once and the recorded answer confirms it by context`() {
        val sent = loaded().sent(Command.SetBrightness(listOf(CEILING), brightness = 40))
        assertEquals(ControlState.Light(isOn = true, brightness = 40), sent.states[CEILING])
        assertTrue(CEILING in sent.pending)
        val written = sent.apply(HomeInput.Written(KEY, messageId = 5))
        val answered = recorded("call_service").fold(written) { home, message -> home.received(message) }
        assertTrue(answered.pending.isEmpty() && answered.errors.isEmpty())
        val reported = ControlState.Light(isOn = true, brightness = 60, colourTemperature = 2700)
        assertEquals(reported, answered.states[CEILING])
    }

    @Test
    fun `an answered command the control does not follow ends as no effect`() {
        val home =
            loaded()
                .sent(Command.TurnOn(listOf(CEILING)))
                .apply(HomeInput.Written(KEY, messageId = 1))
                .apply(answer(messageId = 1, contextId = "other"))
                .apply(HomeInput.WindowOver(KEY))
        assertEquals(CommandError.NoEffect, home.errors[CEILING])
        assertEquals(ControlState.Light(isOn = false), home.states[CEILING])
    }

    @Test
    fun `a refused command returns the card and keeps the reason`() {
        val home =
            loaded()
                .sent(Command.TurnOn(listOf(CEILING)))
                .apply(HomeInput.Written(KEY, messageId = 1))
                .apply(answer(messageId = 1, refusal = "Unable to find"))
        assertEquals(CommandError.Rejected("Unable to find"), home.errors[CEILING])
        assertEquals(ControlState.Light(isOn = false), home.states[CEILING])
    }

    @Test
    fun `a lost connection ends a written command and holds an unwritten one for the rest of its hold`() {
        val lamp = ControlId("light.floor_lamp")
        val lost =
            loaded()
                .sent(Command.TurnOn(listOf(CEILING)))
                .apply(HomeInput.Written(KEY, messageId = 1))
                .sent(Command.TurnOn(listOf(lamp)), key = 2)
                .apply(HomeInput.ConnectionLost)
        assertEquals(CommandError.ConnectionLost, lost.errors[CEILING])
        assertEquals(setOf(lamp), lost.pending)
        assertEquals(CommandError.NotConnected, lost.apply(HomeInput.HoldOver(2)).errors[lamp])
    }

    @Test
    fun `a partial load while the server starts removes nothing, a load once it runs does`() {
        val home = loaded()
        val partial = snapshot().filterKeys { it.startsWith("light.") }
        val starting = home.apply(HomeInput.Loaded(source(partial, state = "NOT_RUNNING").copy(devices = emptyList())))
        assertEquals(home.controls.keys, starting.controls.keys)
        assertEquals(home.devices.size, starting.devices.size)
        val running = starting.apply(HomeInput.Loaded(source(partial).copy(entities = emptyList())))
        assertTrue(running.controls.keys.all { it.value.startsWith("light.") })
    }

    @Test
    fun `recorded tidy instance maps its players, the TV's remote, a calendar, a thermostat and weather details`() {
        val home = loaded()
        val tv = home.controls.getValue(TV)
        val remote = ControlId("remote.living_room_tv")
        val keys = RemoteKey.entries.toSet()
        assertEquals(listOf(ControlKind.Tv, remote, keys), listOf(tv.kind, tv.remote?.control, tv.remote?.keys))
        assertTrue(home.controls.getValue(remote).isAuxiliary)
        val sources = listOf("Apple TV", "Live TV", "HDMI 2")
        val tvState = ControlState.Media(phase = MediaPhase.Idle, title = null, volume = 0.18, isMuted = false)
        assertEquals(tvState.copy(source = "Live TV", sources = sources), home.states[TV])
        val speaker = home.states.getValue(ControlId("media_player.office_speaker")) as ControlState.Media
        val group = listOf("media_player.living_room_speaker", "media_player.office_speaker").map(::ControlId)
        assertEquals(listOf("Weightless", "Marconi Union", group), listOf(speaker.title, speaker.artist, speaker.group))
        assertTrue(speaker.picture.orEmpty().startsWith("/api/media_player_proxy/media_player.office_speaker?token="))
        val thermostat = ControlId("climate.living_room_thermostat")
        val modes = listOf(ClimateMode.Heat, ClimateMode.Off, ClimateMode.Auto)
        assertEquals(modes, home.capabilities(thermostat).climateModes)
        assertEquals(ClimateAction.Heating, (home.states.getValue(thermostat) as ControlState.Climate).action)
        val light = home.capabilities(CEILING)
        assertEquals(2200 to 6500, light.minColourTemperature to light.maxColourTemperature)
        val weather = checkNotNull(home.weather)
        assertEquals(listOf(2.1, 82.0, 13.0), listOf(weather.apparentTemperature, weather.humidity, weather.windSpeed))
        val start = Instant.parse("2026-12-02T01:26:00Z")
        val end = start.plusSeconds(TWO_HOURS).toEpochMilli()
        val dinner = CalendarEvent(title = "Dinner with Sam", start = start.toEpochMilli(), end = end, isAllDay = false)
        assertEquals(dinner, home.nextEvent(start.minusSeconds(60), ZoneId.of("Europe/Berlin")))
        assertNull(home.nextEvent(start.minusSeconds(THREE_HOURS), ZoneId.of("Europe/Berlin")))
    }

    @Test
    fun `a recorded forecast fills the weather`() {
        val event = recorded("weather_subscribe_forecast").filterIsInstance<EventMessage>().single()
        val forecast = protocolJson.decodeFromJsonElement<ForecastEventJson>(event.event)
        val received = HomeInput.ForecastReceived(forecast.type, forecast.forecast.orEmpty())
        val weather = loaded().apply(received).weather
        val daily = checkNotNull(weather).daily
        assertEquals(WeatherCondition.Cloudy, daily.first().condition)
        assertEquals(7, daily.size)
    }

    @Test
    fun `a load that finishes after sign-out does not bring the forgotten home back`() {
        val state =
            ClientState(
                routes = MutableStateFlow(Routes(local = null, internet = null)),
                announcements = MutableStateFlow(emptyList()),
                localNetworkAllowed = MutableStateFlow(true),
                started = MutableStateFlow(true),
                errorDuration = 5.seconds,
                scope = CoroutineScope(Job()),
            )
        val server = Server(id = null, homeName = "", internalAddress = null, externalAddresses = emptyList())
        state.signIn.value = signIn(server)
        val generation = state.generation
        state.forget()
        state.update(HomeInput.Loaded(source(snapshot())), generation)
        state.loaded(isRunning = true, generation = generation)
        assertNull(state.home.value)
        assertEquals(Connection.Reconnecting, state.connection.value)
    }

    private fun Home.capabilities(control: ControlId) = controls.getValue(control).capabilities

    private fun Home.sent(command: Command, key: Long = KEY) =
        apply(HomeInput.Sent(command.toCalls(key), isOffline = false))

    private fun Home.received(message: ServerMessage): Home =
        when (message) {
            is EventMessage -> apply(HomeInput.StatesChanged(protocolJson.decodeFromJsonElement(message.event)))
            is ResultMessage -> apply(answer(message.id, contextId = message.contextId()))
            is AuthInvalidMessage, AuthOkMessage, AuthRequiredMessage -> this
        }

    private fun ResultMessage.contextId(): String? {
        val context = (result as? JsonObject)?.get("context") ?: return null
        return protocolJson.decodeFromJsonElement<ContextJson>(context).id
    }

    private fun answer(messageId: Int, contextId: String? = null, refusal: String? = null) =
        HomeInput.Answered(messageId = messageId, isSuccess = refusal == null, contextId = contextId, refusal = refusal)

    private fun loaded(): Home = Home().apply(HomeInput.Loaded(source(snapshot())))

    private fun source(states: Map<String, CompressedStateJson>, state: String = "RUNNING") =
        Source(
            config = decode<ConfigJson>("get_config").copy(state = state),
            floors = decode("floor_registry_list"),
            areas = decode("area_registry_list"),
            devices = decode("device_registry_list"),
            entities = decode("entity_registry_list"),
            states = states.mapValues { (id, compressed) -> compressed.expand(id) },
        )

    private fun snapshot(): Map<String, CompressedStateJson> {
        val event = recorded("subscribe_entities").filterIsInstance<EventMessage>().single()
        return protocolJson.decodeFromJsonElement<EntityChangesJson>(event.event).a
    }

    // A recorded file holds one frame or a list of frames, as the server sent them.
    private fun recorded(command: String): List<ServerMessage> {
        val element = protocolJson.parseToJsonElement(fixture(command))
        val frames = if (command == "subscribe_entities") listOf(element) else (element as JsonArray).toList()
        return frames.flatMap { decodeFrame(it.toString()) }
    }

    private inline fun <reified T> decode(command: String): T = protocolJson.decodeFromString(fixture(command))

    private fun fixture(command: String): String = checkNotNull(javaClass.getResource("/tidy/$command.json")).readText()
}

private val CEILING = ControlId("light.living_room_ceiling")
private val TV = ControlId("media_player.living_room_tv")
private const val KEY = 1L
private const val TWO_HOURS = 7200L
private const val THREE_HOURS = 10_800L
