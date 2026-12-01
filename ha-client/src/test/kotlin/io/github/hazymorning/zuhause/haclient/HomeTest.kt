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
import kotlin.time.Duration.Companion.seconds

class HomeTest {
    @Test
    fun `recorded tidy instance maps to levels, rooms, devices and controls`() {
        val home = loaded()
        val counts = listOf(home.levels.size, home.rooms.size, home.devices.size, home.controls.size)
        assertEquals(listOf(3, 10, 60, 175), counts)
        val light = home.controls.getValue(CEILING)
        assertEquals(CardType.Light, light.cardType)
        assertTrue(light.capabilities.canSetBrightness && light.capabilities.canSetColourTemperature)
        assertEquals(RoomId("living_room"), home.devices.single { it.id == light.device }.room)
        assertEquals(ControlState.Light(isOn = false), home.states[CEILING])
        assertEquals(listOf(ControlId("weather.home_forecast")), home.weatherCandidates)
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
private const val KEY = 1L
