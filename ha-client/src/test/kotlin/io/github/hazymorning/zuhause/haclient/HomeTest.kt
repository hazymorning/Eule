package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AuthInvalidMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthOkMessage
import io.github.hazymorning.zuhause.haclient.protocol.AuthRequiredMessage
import io.github.hazymorning.zuhause.haclient.protocol.ClientMessage
import io.github.hazymorning.zuhause.haclient.protocol.CompressedStateJson
import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.ContextJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityChangesJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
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
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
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
    fun `a scene and a script tell when they last ran, and nothing before their first run`() {
        val ran = "2026-12-06T17:40:12.345678+00:00"
        val states = snapshot().toMutableMap()
        states[SCENE.value] = states.getValue(SCENE.value).copy(s = ran)
        val script = states.getValue(SCRIPT.value)
        states[SCRIPT.value] = script.copy(a = JsonObject(script.a + ("last_triggered" to JsonPrimitive(ran))))
        val home = Home().apply(HomeInput.Loaded(source(states)))
        val at = Instant.parse("2026-12-06T17:40:12.345678Z")
        assertEquals(listOf(at, at), listOf(home.lastRun(SCENE), home.lastRun(SCRIPT)))
        assertNull(loaded().lastRun(SCENE))
        assertNull(loaded().lastRun(SCRIPT))
        assertNull(home.lastRun(CEILING))
    }

    @Test
    fun `an update on offer, the people of the home and a battery's charging come from the recorded states`() {
        val states = snapshot().toMutableMap()
        val firmware = states.getValue(FIRMWARE.value)
        val offered =
            mapOf(
                "latest_version" to JsonPrimitive("1.123.0"),
                "in_progress" to JsonPrimitive(true),
                "update_percentage" to JsonPrimitive(41.6),
            )
        states[FIRMWARE.value] = firmware.copy(s = "on", a = JsonObject(firmware.a + offered))
        states[CHARGING.value] = CompressedStateJson(s = "on", a = deviceClass("battery_charging"))
        states[LOW.value] = CompressedStateJson(s = "on", a = deviceClass("battery"))
        val charger = EntityJson(entityId = CHARGING.value, deviceId = WINDOW_DEVICE)
        val home = Home().apply(HomeInput.Loaded(source(states).run { copy(entities = entities + charger) }))
        val update =
            PendingUpdate(
                id = FIRMWARE,
                title = null,
                name = "Floor Lamp Firmware",
                installed = "1.122.2",
                latest = "1.123.0",
                isInstalling = true,
                progress = 42,
                canInstall = true,
                installsItself = false,
                device = DeviceId("3ecb3b58c0d670099e1ba1dc68d1652b"),
                changedAt = Instant.ofEpochMilli(1_796_165_780_492L),
            )
        assertEquals(listOf(update), home.updates)
        assertEquals(emptyList<PendingUpdate>(), loaded().updates)
        val alex =
            Person(
                id = ControlId("person.alex"),
                name = "Alex",
                userId = "ffc207a56ad34cb89115692149d1a50f",
                picture = null,
            )
        assertEquals(listOf(alex), home.people)
        assertEquals(listOf(true, false), listOf(home, loaded()).map { it.isCharging(WINDOW_BATTERY) })
        assertTrue(listOf(WINDOW_BATTERY, LOW).all { home.controls.getValue(it).isBattery })
    }

    @Test
    fun `a command shows its expectation at once and the recorded report confirms it`() {
        val sent = loaded().sent(Command.SetBrightness(listOf(CEILING), brightness = 60))
        assertEquals(ControlState.Light(isOn = true, brightness = 60), sent.states[CEILING])
        assertTrue(CEILING in sent.pending)
        val written = sent.apply(HomeInput.Written(KEY, messageId = 5))
        val answered = recorded("call_service").fold(written) { home, message -> home.received(message) }
        assertTrue(answered.pending.isEmpty() && answered.errors.isEmpty())
        val reported = ControlState.Light(isOn = true, brightness = 60, colourTemperature = 2700)
        assertEquals(reported, answered.states[CEILING])
    }

    @Test
    fun `a lamp that reports another brightness in the call's name keeps what was set until it has settled`() {
        val written =
            loaded()
                .sent(Command.SetBrightness(listOf(CEILING), brightness = 40))
                .apply(HomeInput.Written(KEY, messageId = 5))
        val followed = recorded("call_service").fold(written) { home, message -> home.received(message) }
        assertEquals(ControlState.Light(isOn = true, brightness = 40), followed.states[CEILING])
        assertTrue(CEILING in followed.pending)
        val settled = followed.apply(HomeInput.Settled(KEY))
        assertTrue(settled.pending.isEmpty())
        assertEquals(60, (settled.states[CEILING] as ControlState.Light).brightness)
        assertTrue(settled.apply(HomeInput.WindowOver(KEY)).errors.isEmpty())
    }

    @Test
    fun `a later command to a lamp stands for the earlier one, whose window ends without an error`() {
        val first =
            loaded()
                .sent(Command.SetBrightness(listOf(CEILING), brightness = 40))
                .apply(HomeInput.Written(KEY, messageId = 1))
                .apply(answer(messageId = 1, contextId = "first"))
        val second = first.sent(Command.SetBrightness(listOf(CEILING), brightness = 60), key = 2)
        assertEquals(ControlState.Light(isOn = true, brightness = 60), second.states[CEILING])
        val written = second.apply(HomeInput.Written(2, messageId = 5))
        val reported = recorded("call_service").fold(written) { home, message -> home.received(message) }
        val over = reported.apply(HomeInput.WindowOver(KEY))
        assertTrue(over.pending.isEmpty() && over.errors.isEmpty())
    }

    @Test
    fun `a command builds on what the one before it expects, and its refusal fails nothing a later one stands for`() {
        val dimmed =
            loaded()
                .sent(Command.SetBrightness(listOf(CEILING), brightness = 40))
                .apply(HomeInput.Written(KEY, messageId = 1))
        val tuned = dimmed.sent(Command.SetColourTemperature(listOf(CEILING), colourTemperature = 3000), key = 2)
        val expected = ControlState.Light(isOn = true, brightness = 40, colourTemperature = 3000)
        assertEquals(expected, tuned.states[CEILING])
        val refused = tuned.apply(answer(messageId = 1, refusal = "Failed to send request"))
        assertTrue(refused.errors.isEmpty())
        assertEquals(setOf(CEILING), refused.pending)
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
        assertEquals(tvState.copy(source = "Live TV", sources = sources, app = "Live TV"), home.states[TV])
        val speaker = home.states.getValue(ControlId("media_player.office_speaker")) as ControlState.Media
        val group = listOf("media_player.living_room_speaker", "media_player.office_speaker").map(::ControlId)
        assertEquals(listOf("Weightless", "Marconi Union", group), listOf(speaker.title, speaker.artist, speaker.group))
        assertTrue(speaker.picture.orEmpty().startsWith("/api/media_player_proxy/media_player.office_speaker?token="))
        // Without the time it stood there, a position does not move on.
        assertEquals(listOf(485.0, 120.0, null), listOf(speaker.duration, speaker.position, speaker.elapsedAt(0)))
        assertTrue(tv.capabilities.canStepVolume && !tv.capabilities.canSeek)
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
    fun `a recorded robot vacuum maps to its activity, its actions and its suction, and runs by its own actions`() {
        val home = loaded()
        val vacuum = home.controls.getValue(VACUUM)
        val actions = setOf(VacuumAction.Start, VacuumAction.Pause, VacuumAction.Stop, VacuumAction.ReturnHome)
        assertEquals(CardType.Vacuum to actions, vacuum.cardType to vacuum.capabilities.vacuumActions)
        assertEquals(listOf("quiet", "balanced", "turbo", "max"), vacuum.capabilities.fanSpeeds)
        assertEquals(ControlState.Vacuum(VacuumPhase.Docked, fanSpeed = "balanced"), home.states[VACUUM])
        val battery = home.controls.getValue(ControlId("sensor.robot_vacuum_battery"))
        assertEquals(true to vacuum.device, battery.isBattery to battery.device)
        val start = Command.Vacuum(listOf(VACUUM), VacuumAction.Start).toCalls(KEY).single()
        assertEquals("vacuum" to "start", start.domain to start.service)
        val dock = Command.Vacuum(listOf(VACUUM), VacuumAction.ReturnHome).toCalls(KEY).single()
        assertEquals("vacuum" to "return_to_base", dock.domain to dock.service)
        val speed = Command.SetFanSpeed(listOf(VACUUM), speed = "turbo").toCalls(KEY).single()
        val level = speed.data.getValue("fan_speed").jsonPrimitive.content
        assertEquals("set_fan_speed" to "turbo", speed.service to level)
        val started = home.sent(Command.Vacuum(listOf(VACUUM), VacuumAction.Start))
        assertEquals(ControlState.Vacuum(VacuumPhase.Cleaning, fanSpeed = "balanced"), started.states[VACUUM])
    }

    @Test
    fun `a robot vacuum asked to clean its spot calls clean_spot and is expected to clean`() {
        val spot = Command.Vacuum(listOf(VACUUM), VacuumAction.CleanSpot)
        val call = spot.toCalls(KEY).single()
        assertEquals("vacuum" to "clean_spot", call.domain to call.service)
        val cleaning = loaded().sent(spot)
        assertEquals(ControlState.Vacuum(VacuumPhase.Cleaning, fanSpeed = "balanced"), cleaning.states[VACUUM])
    }

    @Test
    fun `a playing track moves on from the position it reported, to its end, and a paused one stays`() {
        val report = """{"+": {"a": {"media_position": 30, "media_position_updated_at": "$NOON+00:00"}}}"""
        val home = loaded().apply(HomeInput.StatesChanged(changes("c", mapOf("living_room_speaker" to report))))
        val playing = home.states.getValue(LIVING_SPEAKER) as ControlState.Media
        val noon = Instant.parse("${NOON}Z").toEpochMilli()
        val elapsed = listOf(noon, noon + TEN_SECONDS, noon + ONE_HOUR).map { playing.elapsedAt(it) }
        assertEquals(listOf(30.0, 40.0, 485.0), elapsed)
        assertEquals(30.0, playing.copy(phase = MediaPhase.Paused).elapsedAt(noon + ONE_HOUR))
    }

    @Test
    fun `a recorded sensor and thermostat history reads as values over time, the unreachable stretch as none`() {
        val sensor = ControlId("sensor.living_room_climate_sensor_temperature")
        val thermostat = ControlId("climate.living_room_thermostat")
        val asked =
            listOf(sensor, thermostat).map { control ->
                val request: ClientMessage = historyMessage(id = 1, control = control, from = NOW)
                val message = protocolJson.parseToJsonElement(protocolJson.encodeToString(request)).jsonObject
                listOf("type", "minimal_response", "no_attributes").map { message.getValue(it).jsonPrimitive.content }
            }
        assertEquals(listOf(listOf(HISTORY, "true", "true"), listOf(HISTORY, "true", "false")), asked)
        val (sensorAnswer, thermostatAnswer) = recorded("history_during_period").map { (it as ResultMessage).result }
        val readings = checkNotNull(sensorAnswer).toReadings(sensor)
        assertEquals(listOf(21.3, 20.8, 21.1, null, 21.1), readings.map { it.value })
        assertEquals(SENSOR_START, readings.first().time)
        assertEquals(listOf(20.6, 20.9), checkNotNull(thermostatAnswer).toReadings(thermostat).map { it.value })
    }

    @Test
    fun `every player of a group gets the whole group, its leader first, however its integration reports it`() {
        // Squeezebox lists its leader last, a Bang & Olufsen listener only its leader and itself, a LinkPlay follower
        // nothing; a Music Assistant group player lists its members but not itself.
        val reports =
            mapOf(
                "sb_one" to player("sb_one", "sb_two", "sb_lead"),
                "sb_two" to player("sb_one", "sb_two", "sb_lead"),
                "sb_lead" to player("sb_one", "sb_two", "sb_lead"),
                "bo_lead" to player("bo_lead", "bo_one", "bo_two", "listener_not_in_hass-1"),
                "bo_one" to player("bo_lead", "bo_one"),
                "bo_two" to player("bo_lead", "bo_two"),
                "lp_lead" to player("lp_lead", "lp_follower"),
                "lp_follower" to player(),
                "ma_group" to player("ma_one", "ma_two", type = "group"),
                "ma_one" to player("ma_one", "ma_two"),
                "ma_two" to player("ma_one", "ma_two"),
                "heos" to """{"s": "idle", "a": {"group_members": null}}""",
                "snapcast" to player("snapcast"),
            )
        val squeezebox =
            listOf("sb_one", "sb_two", "sb_lead").map { EntityJson("media_player.$it", platform = "squeezebox") }
        val home =
            loaded()
                .run { apply(HomeInput.Fetched(entities = source.entities + squeezebox)) }
                .apply(HomeInput.StatesChanged(changes("a", reports)))
        val groups = reports.keys.associateWith { home.group(it).map { member -> member.value.substringAfter('.') } }
        val expected =
            mapOf(
                "sb" to listOf("sb_lead", "sb_one", "sb_two"),
                "bo" to listOf("bo_lead", "bo_one", "bo_two"),
                "lp" to listOf("lp_lead", "lp_follower"),
                "ma" to listOf("ma_group", "ma_one", "ma_two"),
            )
        for ((id, group) in groups) assertEquals(id, expected[id.substringBefore('_')].orEmpty(), group)
        assertTrue(home.capabilities(ControlId("media_player.ma_group")).isGroup)
        // A group player that is off leads no one: its members play on as their own group.
        val off = home.apply(HomeInput.StatesChanged(changes("c", mapOf("ma_group" to """{"+": {"s": "off"}}"""))))
        assertEquals(listOf("ma_one", "ma_two").map { ControlId("media_player.$it") }, off.group("ma_two"))
        assertTrue(off.group("ma_group").isEmpty())
    }

    @Test
    fun `a join and a leave show at once and end when the members report their group, not by the call's context`() {
        val group = listOf(LIVING_SPEAKER, OFFICE_SPEAKER, KITCHEN_SPEAKER)
        val joining = loaded().sent(Command.Join(LIVING_SPEAKER, listOf(KITCHEN_SPEAKER)))
        assertEquals(listOf(group, group), listOf(joining.group(LIVING_SPEAKER), joining.group(KITCHEN_SPEAKER)))
        assertEquals(setOf(LIVING_SPEAKER, KITCHEN_SPEAKER), joining.pending)
        // The leader's state is written in the call's context before its group has changed.
        val answered =
            joining
                .apply(HomeInput.Written(KEY, messageId = 1))
                .apply(answer(messageId = 1, contextId = "join"))
                .apply(HomeInput.StatesChanged(changes("c", mapOf("living_room_speaker" to diff(context = "join")))))
        assertEquals(setOf(LIVING_SPEAKER, KITCHEN_SPEAKER), answered.pending)
        val reports = listOf("living_room_speaker", "kitchen_speaker").associateWith { diff(group) }
        val joined = answered.apply(HomeInput.StatesChanged(changes("c", reports)))
        assertTrue(joined.pending.isEmpty() && joined.errors.isEmpty())
        // The speaker that leaves stops playing, which the leave did not expect of it and which does not fail it.
        val left = listOf(LIVING_SPEAKER, KITCHEN_SPEAKER)
        val leaving = joined.sent(Command.Unjoin(listOf(OFFICE_SPEAKER)), key = 2)
        assertTrue(leaving.group(OFFICE_SPEAKER).isEmpty())
        val after =
            mapOf(
                "office_speaker" to diff(listOf(OFFICE_SPEAKER), state = "idle"),
                "living_room_speaker" to diff(left),
                "kitchen_speaker" to diff(left),
            )
        val done =
            leaving
                .apply(HomeInput.Written(2, messageId = 2))
                .apply(answer(messageId = 2, contextId = "unjoin"))
                .apply(HomeInput.StatesChanged(changes("c", after)))
                .apply(HomeInput.WindowOver(2))
        assertTrue(done.pending.isEmpty() && done.errors.isEmpty())
        assertEquals(listOf(emptyList(), left), listOf(done.group(OFFICE_SPEAKER), done.group(KITCHEN_SPEAKER)))
    }

    @Test
    fun `a bundle shows its players as one, by the member that takes each part, and sends each command there`() {
        val raw = loaded()
        val bundles = listOf(PlayerBundle(main = TV, members = listOf(TV, LIVING_SPEAKER)))
        val home = raw.bundled(bundles)
        val tv = home.controls.getValue(TV)
        assertEquals(listOf(true, false), listOf(home.controls.getValue(LIVING_SPEAKER).isAuxiliary, tv.isAuxiliary))
        assertEquals(listOf(TV, LIVING_SPEAKER), tv.bundle)
        assertTrue(tv.capabilities.canGroup && tv.capabilities.canSkipNext && tv.capabilities.canSelectSource)
        // What the speaker plays, at its volume, on the TV's input, in the speaker's group.
        val state = home.states.getValue(TV) as ControlState.Media
        val group = listOf(TV, OFFICE_SPEAKER)
        val shown = listOf(state.phase, state.title, state.volume, state.source, state.group)
        assertEquals(listOf(MediaPhase.Playing, "Weightless", 0.25, "Live TV", group), shown)
        assertEquals(group, home.group(OFFICE_SPEAKER))
        // The volume goes to the speaker, on and off and the input to the TV, playback to what plays, which also
        // turns off with the bundle.
        val routed =
            listOf(
                Command.SetVolume(listOf(TV), VOLUME),
                Command.TurnOff(listOf(TV)),
                Command.SelectSource(listOf(TV), "HDMI 2"),
                Command.Pause(listOf(TV)),
                Command.Join(OFFICE_SPEAKER, listOf(TV)),
            ).map(home::routed)
        val expected =
            listOf(
                Command.SetVolume(listOf(LIVING_SPEAKER), VOLUME),
                Command.TurnOff(listOf(TV, LIVING_SPEAKER)),
                Command.SelectSource(listOf(TV), "HDMI 2"),
                Command.Pause(listOf(LIVING_SPEAKER)),
                Command.Join(OFFICE_SPEAKER, listOf(LIVING_SPEAKER)),
            )
        assertEquals(expected, routed)
        // A command to the member shows on the bundle at once, which keeps its structure.
        val sent = raw.sent(home.routed(Command.SetVolume(listOf(TV), VOLUME))).bundled(bundles)
        assertEquals(VOLUME, (sent.states.getValue(TV) as ControlState.Media).volume)
        assertTrue(TV in sent.pending && sent.hasSameStructure(home))
        // Named for the volume, the TV takes it; without bundles, the players are apart again.
        val named = raw.bundled(listOf(bundles.single().copy(roles = mapOf(BundleRole.Volume to TV))))
        assertEquals(Command.SetVolume(listOf(TV), VOLUME), named.routed(Command.SetVolume(listOf(TV), VOLUME)))
        assertEquals(0.18, (named.states.getValue(TV) as ControlState.Media).volume)
        val apart = home.bundled(emptyList())
        assertTrue(apart.hasSameStructure(raw) && !apart.controls.getValue(LIVING_SPEAKER).isAuxiliary)
    }

    @Test
    fun `a bundle with a TV is on as the TV is, and a sound passed through an input is the TV's`() {
        val bundles = listOf(PlayerBundle(main = TV, members = listOf(TV, KITCHEN_SPEAKER)))
        val input = """{"+": {"s": "playing", "a": {"source": "Optical In"}}}"""
        val off = """{"+": {"s": "off"}}"""
        val on = loaded().apply(HomeInput.StatesChanged(changes("c", mapOf("kitchen_speaker" to input))))
        val tvOff = on.apply(HomeInput.StatesChanged(changes("c", mapOf("living_room_tv" to off))))
        val phases = listOf(on, tvOff).map { (it.bundled(bundles).states.getValue(TV) as ControlState.Media).phase }
        assertEquals(listOf(MediaPhase.Idle, MediaPhase.Off), phases)
    }

    @Test
    fun `a TV's app is named where its integration knows the name, not by its id, and in a bundle by its cast`() {
        val named = """{"+": {"s": "playing", "a": {"app_id": "com.netflix.ninja", "app_name": "Netflix"}}}"""
        val bare = """{"+": {"s": "playing", "a": {"app_id": "de.exaring.waipu", "app_name": "de.exaring.waipu"}}}"""
        val apps =
            listOf(named, bare).map { change ->
                val home = loaded().apply(HomeInput.StatesChanged(changes("c", mapOf("living_room_tv" to change))))
                (home.states.getValue(TV) as ControlState.Media).app
            }
        assertEquals(listOf("Netflix", null), apps)
        val bundles = listOf(PlayerBundle(main = TV, members = listOf(TV, KITCHEN_SPEAKER)))
        val cast = """{"+": {"s": "playing", "a": {"app_name": "YouTube"}}}"""
        val casting = loaded().apply(HomeInput.StatesChanged(changes("c", mapOf(KITCHEN to cast))))
        assertEquals("YouTube", (casting.bundled(bundles).states.getValue(TV) as ControlState.Media).app)
    }

    @Test
    fun `a bundle without a TV plays what a member passes through, at the volume of one that is on`() {
        // Music Assistant's player of an amplifier off, as it says while it plays nothing itself, without a volume;
        // the amplifier's own player passing the TV's sound through from HDMI.
        val bundles = listOf(PlayerBundle(main = KITCHEN_SPEAKER, members = listOf(KITCHEN_SPEAKER, OFFICE_SPEAKER)))
        val home = loaded().apply(HomeInput.StatesChanged(changes("c", mapOf(KITCHEN to AMP_OFF, OFFICE to HDMI))))
        val amp = home.bundled(bundles)
        val state = amp.states.getValue(KITCHEN_SPEAKER) as ControlState.Media
        val shown = listOf(state.phase, state.title, state.source, state.volume)
        assertEquals(listOf(MediaPhase.Playing, null, "HDMI", 0.4), shown)
        // The volume and the inputs go to the player that is on, and so does playback, as it leads.
        val routed =
            listOf(
                Command.SetVolume(listOf(KITCHEN_SPEAKER), VOLUME),
                Command.SelectSource(listOf(KITCHEN_SPEAKER), "Wi-Fi"),
                Command.Pause(listOf(KITCHEN_SPEAKER)),
            ).map(amp::routed)
        assertEquals(listOf(listOf(OFFICE_SPEAKER)), routed.map { it.controls }.distinct())
        // Idle, the amplifier's own player keeps the bundle on, whatever Music Assistant's says.
        val idle = home.apply(HomeInput.StatesChanged(changes("c", mapOf(OFFICE to """{"+": {"s": "idle"}}"""))))
        val phase = (idle.bundled(bundles).states.getValue(KITCHEN_SPEAKER) as ControlState.Media).phase
        assertEquals(MediaPhase.Idle, phase)
    }

    @Test
    fun `a member that is the main player of a bundle of its own stands for all of it in another`() {
        // The amplifier of the last test in the TV's bundle, named for its volume by its Music Assistant player.
        val amp = PlayerBundle(main = KITCHEN_SPEAKER, members = listOf(KITCHEN_SPEAKER, OFFICE_SPEAKER))
        val tv = PlayerBundle(TV, listOf(TV, KITCHEN_SPEAKER), roles = mapOf(BundleRole.Volume to KITCHEN_SPEAKER))
        val raw = loaded().apply(HomeInput.StatesChanged(changes("c", mapOf(KITCHEN to AMP_OFF, OFFICE to HDMI))))
        val home = raw.bundled(listOf(amp, tv))
        // The TV shows the amplifier's volume, is on as the TV is, and sends its volume to the amplifier's player that
        // is on, which a command to shows on both bundles at once.
        val state = home.states.getValue(TV) as ControlState.Media
        assertEquals(listOf(MediaPhase.Idle, 0.4, "Live TV"), listOf(state.phase, state.volume, state.source))
        val volume = Command.StepVolume(listOf(TV), isUp = true)
        assertEquals(volume.copy(controls = listOf(OFFICE_SPEAKER)), home.routed(volume))
        val set = Command.SetVolume(listOf(TV), VOLUME)
        val sent = raw.sent(home.routed(set)).bundled(listOf(amp, tv))
        assertEquals(setOf(OFFICE_SPEAKER, KITCHEN_SPEAKER, TV), sent.pending)
        // Bundles made of each other do not go round: the volume still ends at the player that is on.
        val circle = listOf(amp, PlayerBundle(main = OFFICE_SPEAKER, members = listOf(OFFICE_SPEAKER, KITCHEN_SPEAKER)))
        val toAmp = set.copy(controls = listOf(KITCHEN_SPEAKER))
        assertEquals(set.copy(controls = listOf(OFFICE_SPEAKER)), raw.bundled(circle).routed(toAmp))
    }

    @Test
    fun `a player can be in more than one bundle, and shows on its own as the main player of one`() {
        val raw = loaded()
        val kitchen = PlayerBundle(main = KITCHEN_SPEAKER, members = listOf(KITCHEN_SPEAKER, OFFICE_SPEAKER))
        val tv = PlayerBundle(main = TV, members = listOf(TV, KITCHEN_SPEAKER))
        val bundles = listOf(kitchen, tv)
        val home = raw.bundled(bundles)
        val hidden = listOf(TV, KITCHEN_SPEAKER, OFFICE_SPEAKER).map { home.controls.getValue(it).isAuxiliary }
        assertEquals(listOf(false, false, true), hidden)
        assertEquals(bundles, listOf(KITCHEN_SPEAKER, TV).map(home::bundleOf))
        // The TV's volume goes to the speaker, and a command to the speaker shows on both bundles it is in.
        val volume = Command.SetVolume(listOf(TV), VOLUME)
        assertEquals(volume.copy(controls = listOf(KITCHEN_SPEAKER)), home.routed(volume))
        assertEquals(setOf(KITCHEN_SPEAKER, TV), raw.sent(home.routed(volume)).bundled(bundles).pending)
    }

    @Test
    fun `a bundle plays, switches and shows the cover of the members it names for them`() {
        val raw = loaded()
        val bundle = PlayerBundle(main = TV, members = listOf(TV, LIVING_SPEAKER, OFFICE_SPEAKER))
        // Named for playback alone, the TV plays nothing: the bundle is on, pauses on the TV and skips nowhere.
        val watching = raw.bundled(listOf(bundle.copy(playback = setOf(TV))))
        val state = watching.states.getValue(TV) as ControlState.Media
        assertEquals(listOf(MediaPhase.Idle, null), listOf(state.phase, state.title))
        assertEquals(Command.Pause(listOf(TV)), watching.routed(Command.Pause(listOf(TV))))
        assertTrue(!watching.capabilities(TV).canSkipNext && watching.capabilities(TV).canPause)
        // Named for on and off, the TV and the living room speaker switch together.
        val switching = raw.bundled(listOf(bundle.copy(power = setOf(TV, LIVING_SPEAKER))))
        assertEquals(Command.TurnOn(listOf(TV, LIVING_SPEAKER)), switching.routed(Command.TurnOn(listOf(TV))))
        // The cover of the member named for it while that one plays of its own, else that of the one that leads.
        val pictures =
            listOf(OFFICE_SPEAKER, TV).map { member ->
                val covered = raw.bundled(listOf(bundle.copy(roles = mapOf(BundleRole.Cover to member))))
                (covered.states.getValue(TV) as ControlState.Media).picture.orEmpty()
            }
        assertEquals(listOf(true, true), listOf("office_speaker" in pictures[0], "living_room_speaker" in pictures[1]))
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
        assertEquals(listOf(20, 80), daily.take(2).map { it.precipitationChance })
        assertEquals(listOf(0.2, 4.6), daily.take(2).map { it.precipitation })
        assertEquals("mm", weather.precipitationUnit)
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

    private fun deviceClass(name: String) = JsonObject(mapOf("device_class" to JsonPrimitive(name)))

    private fun Home.group(id: String): List<ControlId> = group(ControlId("media_player.$id"))

    private fun Home.group(control: ControlId): List<ControlId> = (states.getValue(control) as ControlState.Media).group

    // A player that plays and can group, as it reports itself: its group_members, and its Music Assistant type.
    private fun player(vararg members: String, type: String? = null): String {
        val list = members.joinToString { "\"media_player.$it\"" }
        val kind = type?.let { """, "mass_player_type": "$it"""" }.orEmpty()
        return """{"s": "playing", "a": {"supported_features": $GROUPING, "group_members": [$list]$kind}}"""
    }

    // A change to a player's report: its group, its state, the context it was written in.
    private fun diff(group: List<ControlId>? = null, state: String? = null, context: String? = null): String {
        val parts =
            listOfNotNull(
                group?.let { members -> """"a": {"group_members": [${members.joinToString { "\"${it.value}\"" }}]}""" },
                state?.let { """"s": "$it"""" },
                context?.let { """"c": "$it"""" },
            )
        return """{"+": {${parts.joinToString()}}}"""
    }

    // A subscribe_entities event that adds ("a") or changes ("c") the media players named by their object ids.
    private fun changes(kind: String, players: Map<String, String>): EntityChangesJson {
        val entries = players.entries.joinToString { (id, json) -> "\"media_player.$id\": $json" }
        return protocolJson.decodeFromString("""{"$kind": {$entries}}""")
    }

    private fun Home.sent(command: Command, key: Long = KEY) =
        apply(HomeInput.Sent(command.toCalls(key), isOffline = false, at = 0))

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
private val FIRMWARE = ControlId("update.floor_lamp_firmware")
private val WINDOW_BATTERY = ControlId("sensor.living_room_window_battery")
private val CHARGING = ControlId("binary_sensor.living_room_window_charging")
private val LOW = ControlId("binary_sensor.patio_door_battery_low")
private const val WINDOW_DEVICE = "e139225f7db0ed2d34f5e2d034b58413"
private val SCENE = ControlId("scene.movie_night")
private val SCRIPT = ControlId("script.good_night")
private val TV = ControlId("media_player.living_room_tv")
private val VACUUM = ControlId("vacuum.robot_vacuum")
private val LIVING_SPEAKER = ControlId("media_player.living_room_speaker")
private val OFFICE_SPEAKER = ControlId("media_player.office_speaker")
private val KITCHEN_SPEAKER = ControlId("media_player.kitchen_speaker")
private const val KITCHEN = "kitchen_speaker"
private const val OFFICE = "office_speaker"

// A Music Assistant player that is off, which reports no volume then.
private const val AMP_OFF = """{"+": {"s": "off"}, "-": {"a": ["volume_level", "is_volume_muted", "media_title"]}}"""

// An amplifier that passes a TV's sound through from HDMI and can choose its input.
private const val HDMI =
    """{"+": {"s": "playing", "a": {"source": "HDMI", "source_list": ["Wi-Fi", "HDMI"], "supported_features": """ +
        """548285}}, "-": {"a": ["media_title", "media_artist"]}}"""
private const val GROUPING = 524_288
private const val VOLUME = 0.3
private const val KEY = 1L
private const val TWO_HOURS = 7200L
private const val THREE_HOURS = 10_800L
private const val NOON = "2026-12-02T12:00:00"
private const val TEN_SECONDS = 10_000L
private const val ONE_HOUR = 3_600_000L
private const val SENSOR_START = 1_796_172_416_480L
private val NOW = Instant.parse("${NOON}Z")
private const val HISTORY = "history/history_during_period"
