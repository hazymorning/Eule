// The glossary makes this the one file where Home Assistant's terms become the app's, and its domain and
// attribute names are written as they are on the wire.
@file:Suppress("TooManyFunctions", "StringLiteralDuplication")

package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AreaJson
import io.github.hazymorning.zuhause.haclient.protocol.CallServiceMessage
import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.DeviceJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
import io.github.hazymorning.zuhause.haclient.protocol.ForecastJson
import io.github.hazymorning.zuhause.haclient.protocol.HistoryDuringPeriodMessage
import io.github.hazymorning.zuhause.haclient.protocol.HistoryStateJson
import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlJson
import io.github.hazymorning.zuhause.haclient.protocol.StateJson
import io.github.hazymorning.zuhause.haclient.protocol.TargetJson
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.security.MessageDigest
import java.time.DateTimeException
import java.time.Instant
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import kotlin.math.roundToInt

/**
 * The home that recorded command results describe, as self-setup sees it. [result] gives the JSON result of a
 * command by its fixture name, such as `area_registry_list` or `get_states`.
 */
public fun recordedHome(result: (command: String) -> String): Home {
    val source =
        Source(
            config = protocolJson.decodeFromString(result("get_config")),
            floors = protocolJson.decodeFromString(result("floor_registry_list")),
            areas = protocolJson.decodeFromString(result("area_registry_list")),
            devices = protocolJson.decodeFromString(result("device_registry_list")),
            entities = protocolJson.decodeFromString(result("entity_registry_list")),
            states = protocolJson.decodeFromString<List<StateJson>>(result("get_states")).associateBy { it.entityId },
        )
    return Home().apply(HomeInput.Loaded(source))
}

internal fun Source.toStructure(): Structure {
    val disabledDevices = devices.filter { it.disabledBy != null }.map { it.id }.toSet()
    val registered = entities.associateBy { it.entityId }
    val enabled = entities.filter { it.disabledBy == null && it.deviceId !in disabledDevices }
    val remotes = remotes(enabled)
    val names = Names(entities, devices)
    val keyTargets = remotes.values.mapNotNullTo(mutableSetOf()) { it.control.takeIf { id -> id.domain == "remote" } }
    val mapped =
        enabled.map { entity -> entity.toControl(states[entity.entityId], names).withRemote(remotes, keyTargets) } +
            states.values.filter { it.entityId !in registered }.map { it.toControl() }
    val controls = mapped.withMusicAssistant(enabled, devices, states)
    val weather = controls.map { it.id }.filter { it.domain == "weather" && registered[it.value].hasNoCategory }
    return Structure(
        name = config?.locationName.orEmpty(),
        language = config?.language.orEmpty(),
        levels = floors.map { Level(id = LevelId(it.floorId), name = it.name, number = it.level) },
        rooms = areas.map { it.toRoom() },
        devices = devices.filter { it.disabledBy == null }.map { it.toDevice(devices, controls) },
        controls = controls.associateBy { it.id },
        weatherControls = weather.sortedBy { it.value },
    )
}

private val EntityJson?.hasNoCategory: Boolean get() = this?.entityCategory == null

private fun AreaJson.toRoom(): Room =
    Room(
        id = RoomId(areaId),
        name = name,
        level = floorId?.let(::LevelId),
        aliases = aliases,
        temperatureSource = temperatureEntityId?.let(::ControlId),
        humiditySource = humidityEntityId?.let(::ControlId),
        image = picture?.let(::originalImage),
        createdAt = createdAt,
        icon = icon,
    )

// An uploaded picture's own file, not the copy of at most 512 px a side that the registry names (image_upload's
// ImageServeView serves "original" or such a size).
internal fun originalImage(picture: String): String =
    if (picture.startsWith(IMAGE_SERVE)) picture.substringBeforeLast('/') + "/original" else picture

internal const val IMAGE_SERVE = "/api/image/serve/"

private fun DeviceJson.toDevice(devices: List<DeviceJson>, controls: List<Control>): Device {
    val parent = parentDeviceId?.let { id -> devices.find { it.id == id } }
    return Device(
        id = DeviceId(id),
        name = shownName.orEmpty(),
        isUserNamed = !nameByUser.isNullOrEmpty(),
        room = (areaId ?: parent?.areaId)?.let(::RoomId),
        parent = parentDeviceId?.let(::DeviceId),
        model = model,
        manufacturer = manufacturer,
        linked = if (parentDeviceId == null) linked(devices) else emptyList(),
        mainControl =
        controls
            .filter { it.device?.value == id && !it.isAuxiliary }
            .minWithOrNull(compareBy<Control> { it.mainRank }.thenBy { it.id.value })
            ?.id,
    )
}

// The rule of config/device_registry/list_linked_devices: other top devices sharing an identifier or connection.
private fun DeviceJson.linked(devices: List<DeviceJson>): List<DeviceId> {
    val keys = identifiers.toSet() + connections.toSet()
    return devices
        .filter { it.id != id && it.parentDeviceId == null && (it.identifiers + it.connections).any(keys::contains) }
        .map { DeviceId(it.id) }
}

private fun EntityJson.toControl(state: StateJson?, names: Names): Control {
    val id = ControlId(entityId)
    val attributes = state?.attributes ?: JsonObject(emptyMap())
    val kind = kind(id.domain, attributes)
    val isAuxiliary = entityCategory in AUXILIARY_CATEGORIES || hiddenBy != null || platform in AUXILIARY_PLATFORMS
    return Control(
        id = id,
        device = deviceId?.let(::DeviceId),
        room = areaId?.let(::RoomId),
        cardType = cardType(id.domain, attributes),
        kind = kind,
        capabilities = capabilities(id.domain, attributes, options),
        includes = includes(id.domain, platform, attributes),
        isAuxiliary = isAuxiliary || id.domain.isAuxiliaryDomain,
        mainRank = if (deviceId != null && originalName.isNullOrEmpty()) 0 else mainRank(id.domain, kind),
        name = names.of(this, state?.attributes),
        isUserNamed = name != null,
        unit = attributes.string("unit_of_measurement"),
        integration = platform,
        isBattery = id.isBattery(attributes),
    )
}

private fun remotes(entities: List<EntityJson>): Map<ControlId, Remote> {
    val remotes = entities.filter { it.domain == "remote" && it.platform in remoteKeys }.associateBy { it.deviceId }
    val players = entities.filter { it.domain == "media_player" }
    return players.mapNotNull { player -> player.remote(remotes)?.let { ControlId(player.entityId) to it } }.toMap()
}

// A TV takes keys through the remote entity of its device, or, on LG webOS, through the player itself.
private fun EntityJson.remote(remotes: Map<String?, EntityJson>): Remote? =
    if (platform == WEBOS) {
        Remote(ControlId(entityId), webOsButtons)
    } else {
        deviceId?.let(remotes::get)?.let { Remote(ControlId(it.entityId), remoteKeys.getValue(it.platform)) }
    }

// The remote a TV takes keys through is not a card of its own.
private fun Control.withRemote(remotes: Map<ControlId, Remote>, keyTargets: Set<ControlId>): Control =
    when (id) {
        in remotes -> copy(remote = remotes.getValue(id))
        in keyTargets -> copy(isAuxiliary = true)
        else -> this
    }

private val EntityJson.domain: String get() = entityId.substringBefore('.')

/**
 * Music Assistant adds a player for each speaker it plays on, on a device of its own, beside the speaker's players from
 * the integrations it plays through. Its player is the one to control, as its documentation says: it holds Music
 * Assistant's queue and groups. So while it is available it stands for its speaker on the speaker's own device, in the
 * speaker's room and card, and the speaker's other players step back; while it is not, as when Music Assistant is
 * down, they stand for the speaker again. A TV keeps its own player, which takes its keys, sources and power, and so
 * does a speaker whose Music Assistant player is hidden in Home Assistant.
 */
private fun List<Control>.withMusicAssistant(
    entities: List<EntityJson>,
    devices: List<DeviceJson>,
    states: Map<String, StateJson>,
): List<Control> {
    val byId = associateBy { it.id.value }
    val players = entities.filter { it.domain == "media_player" && it.entityId in byId }
    val (assistant, others) = players.partition { it.platform == MUSIC_ASSISTANT }
    val speakers =
        assistant.filter { it.uniqueId?.startsWith(DISPLAY) == false && !byId.getValue(it.entityId).isAuxiliary }
    val isTv = { player: EntityJson -> byId.getValue(player.entityId).run { remote != null || kind == ControlKind.Tv } }
    val claimed = mutableSetOf<String>()
    val changed = mutableMapOf<String, Control>()
    for (speaker in speakers.sortedBy { it.entityId }) {
        val twins = speaker.twins(others, devices).filter { it.entityId !in claimed }
        if (twins.isEmpty() || twins.any(isTv)) continue
        claimed += twins.map { it.entityId }
        val isAvailable = states[speaker.entityId]?.state.let { it != null && it != UNAVAILABLE }
        val own = byId.getValue(speaker.entityId)
        val first = twins.first()
        changed[speaker.entityId] =
            own.copy(
                device = first.deviceId?.let(::DeviceId) ?: own.device,
                room = own.room ?: first.areaId?.let(::RoomId),
                isAuxiliary = !isAvailable,
            )
        if (isAvailable) twins.forEach { changed[it.entityId] = byId.getValue(it.entityId).copy(isAuxiliary = true) }
    }
    return map { changed[it.id.value] ?: it }
}

// The players of the speaker a Music Assistant player plays on, the one it names first. Its unique id is its player
// id: the entity id of a player it takes from Home Assistant, the unique id that Google Cast, Sonos and Squeezebox
// give the same speaker, and for AirPlay and Sonos an id that carries the speaker's hardware address, which a device
// lists among its connections. Then the players of devices linked to theirs, the same speaker by another integration.
private fun EntityJson.twins(players: List<EntityJson>, devices: List<DeviceJson>): List<EntityJson> {
    val id = uniqueId ?: return emptyList()
    val mac = macIn(id)
    val addressed = devices.filter { device -> mac != null && device.connections.any { it == listOf("mac", mac) } }
    val named = players.filter { it.entityId == id || it.uniqueId == id }
    val found = named + players.filter { player -> addressed.any { it.id == player.deviceId } }
    val own = found.mapNotNull { player -> devices.find { it.id == player.deviceId } }
    val linked = own.flatMap { it.linked(devices) }.map { it.value }.toSet()
    return (found + players.filter { it.deviceId in linked }).distinct()
}

// The hardware address in a Music Assistant player id, written as Home Assistant writes one: an AirPlay player's id
// is "ap" and the address, a Sonos player's "RINCON_", the address and a port, and a Squeezelite player's the address.
private fun macIn(playerId: String): String? {
    val digits = playerId.removePrefix("ap").removePrefix("RINCON_").replace(":", "").take(MAC_DIGITS).lowercase()
    val isAddress = digits.length == MAC_DIGITS && digits.all { it in HEX_DIGITS }
    return if (isAddress) digits.chunked(2).joinToString(":") else null
}

private fun StateJson.toControl(): Control {
    val id = ControlId(entityId)
    val kind = kind(id.domain, attributes)
    return Control(
        id = id,
        device = null,
        room = null,
        cardType = cardType(id.domain, attributes),
        kind = kind,
        capabilities = capabilities(id.domain, attributes, options = NO_DATA),
        includes = includes(id.domain, platform = "", attributes),
        isAuxiliary = id.domain.isAuxiliaryDomain,
        mainRank = mainRank(id.domain, kind),
        name = stateName(entityId, attributes),
        isUserNamed = false,
        unit = attributes.string("unit_of_measurement"),
        isBattery = id.isBattery(attributes),
    )
}

private fun ControlId.isBattery(attributes: JsonObject): Boolean =
    domain == "sensor" && attributes.string("device_class") == "battery"

private fun cardType(domain: String, attributes: JsonObject): CardType =
    when (domain) {
        "climate" -> if (attributes.hasFeature(CLIMATE_TARGET_TEMPERATURES)) CardType.Climate else CardType.Generic
        "water_heater" -> if (attributes.hasFeature(WATER_HEATER_TARGET)) CardType.Climate else CardType.Generic
        else -> cardTypes[domain] ?: CardType.Generic
    }

private fun kind(domain: String, attributes: JsonObject): ControlKind? {
    val deviceClass = attributes.string("device_class")
    val isEnum = domain == "sensor" && (deviceClass == "enum" || "options" in attributes)
    return if (isEnum) ControlKind.Enum else deviceClass?.let(kinds::get)
}

// options are the entity registry entry's.
private fun capabilities(domain: String, attributes: JsonObject, options: JsonObject): Capabilities =
    when (domain) {
        "light" -> {
            lightCapabilities(attributes)
        }

        "climate" -> {
            val modes = attributes.strings("hvac_modes").mapNotNull(climateModes::get)
            targetCapabilities(attributes).copy(climateModes = modes)
        }

        "water_heater" -> {
            targetCapabilities(attributes)
        }

        "media_player" -> {
            mediaCapabilities(attributes)
        }

        "cover" -> {
            Capabilities(
                canSetPosition = attributes.hasFeature(COVER_POSITION),
                canTilt = attributes.hasFeature(COVER_TILT),
            )
        }

        "valve" -> {
            Capabilities(canSetPosition = attributes.hasFeature(VALVE_POSITION))
        }

        // Home Assistant fills in a default code set in the lock's options, and its frontend then asks for none.
        "lock" -> {
            val defaultCode = (options["lock"] as? JsonObject)?.string("default_code")
            Capabilities(needsCode = attributes.string("code_format") != null && defaultCode.isNullOrEmpty())
        }

        "vacuum" -> {
            vacuumCapabilities(attributes)
        }

        else -> {
            Capabilities()
        }
    }

// What a robot vacuum can be asked to do, and its levels of suction where it takes one; the deprecated features, such
// as turning on and off, ask nothing of a vacuum of today, so none of them counts.
private fun vacuumCapabilities(attributes: JsonObject): Capabilities =
    Capabilities(
        vacuumActions = vacuumFeatures.filterValues { attributes.hasFeature(it) }.keys,
        fanSpeeds = if (attributes.hasFeature(VACUUM_FAN_SPEED)) attributes.strings("fan_speed_list") else emptyList(),
    )

// The range of targets a thermostat or water heater takes, and its step between them.
private fun targetCapabilities(attributes: JsonObject): Capabilities =
    Capabilities(
        minTemperature = attributes.double("min_temp"),
        maxTemperature = attributes.double("max_temp"),
        temperatureStep = attributes.double("target_temp_step"),
    )

private fun lightCapabilities(attributes: JsonObject): Capabilities {
    val modes = attributes.strings("supported_color_modes")
    val canSetColourTemperature = COLOUR_TEMPERATURE_MODE in modes
    val kelvin = { key: String -> attributes.double(key)?.takeIf { canSetColourTemperature }?.roundToInt() }
    return Capabilities(
        canSetBrightness = modes.any { it != "onoff" },
        canSetColour = modes.any { it in COLOUR_MODES },
        canSetColourTemperature = canSetColourTemperature,
        minColourTemperature = kelvin("min_color_temp_kelvin"),
        maxColourTemperature = kelvin("max_color_temp_kelvin"),
    )
}

private fun mediaCapabilities(attributes: JsonObject): Capabilities =
    Capabilities(
        canPlay = attributes.hasFeature(MEDIA_PLAY),
        canPause = attributes.hasFeature(MEDIA_PAUSE),
        canSkipNext = attributes.hasFeature(MEDIA_NEXT_TRACK),
        canSkipPrevious = attributes.hasFeature(MEDIA_PREVIOUS_TRACK),
        canSetVolume = attributes.hasFeature(MEDIA_VOLUME_SET),
        canStepVolume = attributes.hasFeature(MEDIA_VOLUME_STEP),
        canMute = attributes.hasFeature(MEDIA_VOLUME_MUTE),
        canSeek = attributes.hasFeature(MEDIA_SEEK),
        canSelectSource = attributes.hasFeature(MEDIA_SELECT_SOURCE),
        canSwitch = attributes.hasFeature(MEDIA_TURN_ON) && attributes.hasFeature(MEDIA_TURN_OFF),
        canGroup = attributes.hasFeature(MEDIA_GROUPING),
        isGroup = attributes.isGroupPlayer,
    )

private fun includes(domain: String, platform: String, attributes: JsonObject): List<ControlId> {
    val isGroupPlatform = platform == "group" && domain in GROUPED_DOMAINS
    val members = attributes.strings("entity_id")
    return if (isGroupPlatform || domain == "group" || domain == "scene") members.map(::ControlId) else emptyList()
}

private fun mainRank(domain: String, kind: ControlKind?): Int {
    val domainRank = MAIN_DOMAINS.indexOf(domain).takeIf { it >= 0 } ?: MAIN_DOMAINS.size
    val kindRank =
        when (domain) {
            "binary_sensor" -> if (kind in MAIN_DETECTOR_KINDS) 0 else 1
            "sensor" -> MAIN_SENSOR_KINDS.indexOf(kind).takeIf { it >= 0 } ?: MAIN_SENSOR_KINDS.size
            else -> 0
        }
    return 1 + MAIN_DOMAIN_STEP * domainRank + kindRank
}

/** The state; [zone] is the server's time zone, in which it writes the local times of calendar events. */
internal fun StateJson.toControlState(zone: ZoneId): ControlState {
    val domain = entityId.substringBefore('.')
    return when {
        state == "unavailable" -> ControlState.Unavailable
        domain in VALUE_DOMAINS -> ControlState.Value(state, state.toDoubleOrNull())
        state == "unknown" -> ControlState.Unknown
        else -> toKnownState(domain, zone) ?: ControlState.Unknown
    }
}

private fun StateJson.toKnownState(domain: String, zone: ZoneId): ControlState? =
    when (domain) {
        "light" -> toLightState()
        in SWITCH_DOMAINS -> ControlState.Switch(isOn = state == "on")
        "binary_sensor" -> ControlState.Detector(isDetected = state == "on")
        "climate", "water_heater" -> toClimateState(domain)
        "cover", "valve" -> coverPhases[state]?.let { ControlState.Cover(it, coverPosition()) }
        "lock" -> lockPhases[state]?.let(ControlState::Lock)
        "vacuum" -> vacuumPhases[state]?.let { ControlState.Vacuum(it, attributes.string("fan_speed")) }
        "media_player" -> mediaPhases[state]?.let(::toMediaState)
        "calendar" -> ControlState.Calendar(attributes.toEvent(zone))
        else -> ControlState.Value(state, state.toDoubleOrNull())
    }

/** The server's time zone; UTC until the server has named one. */
internal val Source.zone: ZoneId
    get() =
        try {
            ZoneId.of(config?.timeZone.orEmpty())
        } catch (_: DateTimeException) {
            ZoneOffset.UTC
        }

private fun StateJson.toLightState(): ControlState.Light {
    val mode = attributes.string("color_mode").takeIf { state == "on" }
    val hs = attributes.numbers("hs_color").takeIf { mode in COLOUR_MODES && it.size == 2 }
    val brightness = attributes.double("brightness").takeIf { mode != null }
    val colourTemperature = attributes.double("color_temp_kelvin").takeIf { mode == COLOUR_TEMPERATURE_MODE }
    return ControlState.Light(
        isOn = state == "on",
        brightness = brightness?.let { (it * FULL / FULL_BRIGHTNESS).roundToInt() },
        colour = hs?.let { Colour(hue = it[0], saturation = it[1]) },
        colourTemperature = colourTemperature?.roundToInt(),
    )
}

// A climate control's state is its mode; a water heater's is its operation mode, which is not one of these.
private fun StateJson.toClimateState(domain: String): ControlState.Climate =
    ControlState.Climate(
        isOn = state != "off",
        temperature = attributes.double("current_temperature"),
        targetTemperature = attributes.double("temperature"),
        mode = climateModes[state].takeIf { domain == "climate" },
        action = attributes.string("hvac_action")?.let(climateActions::get),
    )

// A picture elsewhere than on the server is left out: the app talks to no one else. The player's own copy of such a
// picture is entity_picture_local. A logo an integration shows where it has no cover is no cover, and is left out too
// ([isStandIn]). The group comes from all players' reports together (regrouped). What a TV shows has a name only where
// it is more than its id: an integration that knows no name for an app gives its id, such as "de.exaring.waipu",
// until the app is named in the integration's options.
private fun StateJson.toMediaState(phase: MediaPhase): ControlState.Media =
    ControlState.Media(
        phase = phase,
        title = attributes.string("media_title"),
        artist = attributes.string("media_artist"),
        picture =
        (attributes.string("entity_picture_local") ?: attributes.string("entity_picture").onServer())
            ?.takeUnless(::isStandIn),
        volume = attributes.double("volume_level"),
        isMuted = attributes.boolean("is_volume_muted"),
        source = attributes.string("source"),
        sources = attributes.strings("source_list"),
        duration = attributes.double("media_duration"),
        position = attributes.double("media_position"),
        positionAt = attributes.instant("media_position_updated_at"),
        app = attributes.string("app_name")?.takeIf { it != attributes.string("app_id") },
    )

/**
 * The players whose group, as all players' reports give it, differs from what [reported] holds. Most integrations
 * list the whole group in group_members on every member, the leader first (Sonos, Music Assistant, WiiM, HEOS,
 * Bluesound, LinkPlay); Squeezebox lists its leader last and Snapcast has none; a Bang & Olufsen listener lists only
 * its leader and itself, and a Music Assistant group player its members but not itself. Alone, a player lists itself,
 * nothing or null. Each member gets the whole group, the same leader first. [controls] tell each player's integration.
 */
internal fun regrouped(
    reported: Map<ControlId, ControlState>,
    states: Map<String, StateJson>,
    controls: Map<ControlId, Control>,
): Map<ControlId, ControlState.Media> {
    val players = reported.mapNotNull { (id, state) -> (state as? ControlState.Media)?.let { id to it } }.toMap()
    val lists =
        players.keys.associateWith { id ->
            val isLeaderLast = controls[id]?.integration == SQUEEZEBOX
            states[id.value]?.groupMembers(players.keys, isLeaderLast).orEmpty()
        }
    val leaders = groupLeaders(players, lists, states)
    val groups = players.keys.groupBy { leaders[it] ?: it }
    return buildMap {
        for ((id, state) in players) {
            val leader = leaders[id] ?: id
            val members = groups.getValue(leader) - leader
            val listed = lists.getValue(leader)
            val order = members.sortedBy { member -> listed.indexOf(member).takeIf { it >= 0 } ?: listed.size }
            val group = if (members.isEmpty()) emptyList() else listOf(leader) + order
            if (group != state.group) put(id, state.copy(group = group))
        }
    }
}

// Each player's leader. A group player that is on leads the players it lists; a player that lists itself among
// others follows the first it lists; one that lists no group of its own follows a group that lists it, as its
// leader reports it if it does. A leader that follows another passes its followers on.
private fun groupLeaders(
    players: Map<ControlId, ControlState.Media>,
    lists: Map<ControlId, List<ControlId>>,
    states: Map<String, StateJson>,
): Map<ControlId, ControlId> {
    val leaders = mutableMapOf<ControlId, ControlId>()
    val groupPlayers =
        players.filter { (id, state) -> state.phase != MediaPhase.Off && states[id.value].isGroupPlayer }
    for (group in groupPlayers.keys) {
        val members = lists.getValue(group).filter { it !in groupPlayers && it !in leaders }
        if (members.isNotEmpty()) (members + group).forEach { leaders[it] = group }
    }
    val claims = lists.filter { (id, list) -> id !in groupPlayers && id in list && list.size > 1 }
    for ((id, list) in claims) if (id !in leaders) leaders[id] = list.first()
    for (id in players.keys - leaders.keys) {
        val listing = claims.entries.filter { (_, list) -> id in list }
        val claim = listing.firstOrNull { (claimer, list) -> claimer == list.first() } ?: listing.firstOrNull()
        if (claim != null) leaders[id] = claim.value.first()
    }
    return leaders.mapValues { (_, leader) -> leaders.root(leader) }
}

// The leader a chain of leaders ends at. Reports that contradict each other, as while a group changes, can lead in
// a circle, whose members all take the first of them by id.
private fun Map<ControlId, ControlId>.root(start: ControlId): ControlId {
    val chain = mutableListOf(start)
    var next = get(start)
    while (next != null && next != chain.last() && next !in chain) {
        chain += next
        next = get(next)
    }
    return if (next != null && next != chain.last() && next in chain) {
        chain.subList(fromIndex = chain.indexOf(next), toIndex = chain.size).minBy { it.value }
    } else {
        chain.last()
    }
}

// The players a report lists, the leader first.
private fun StateJson.groupMembers(players: Set<ControlId>, isLeaderLast: Boolean): List<ControlId> {
    val listed = attributes.strings("group_members")
    val ordered = if (isLeaderLast) listed.takeLast(1) + listed.dropLast(1) else listed
    return ordered.mapNotNull { ControlId(it).takeIf(players::contains) }.distinct()
}

// Music Assistant names the kind of each of its players; a group player plays through its members.
private val JsonObject.isGroupPlayer: Boolean get() = string("mass_player_type") == "group"

private val StateJson?.isGroupPlayer: Boolean get() = this?.run { attributes.isGroupPlayer } == true

private fun String?.onServer(): String? = this?.takeIf { it.startsWith("/") }

/**
 * Whether [picture], a player's picture on the server, is a logo its integration shows where it has no cover: the
 * WiiM integration's, which it serves through Home Assistant's media proxy under the name "pywiim:embedded-logo".
 * The proxy's address carries a key of the name ([WIIM_LOGO]), as for every picture of a player, so that the logo is
 * told by its address alone, without fetching it, and no cover's address ever carries that key.
 */
internal fun isStandIn(picture: String): Boolean =
    picture.substringAfter('?', missingDelimiterValue = "").split('&').any { it == "cache=$WIIM_LOGO" }

// The media proxy's key of the WiiM integration's logo: the first 16 hex digits of the SHA-256 of the name it serves
// the logo under, as Home Assistant keys the picture of a player.
private val WIIM_LOGO: String =
    MessageDigest.getInstance("SHA-256")
        .digest("pywiim:embedded-logo".toByteArray())
        .joinToString(separator = "") { "%02x".format(it) }
        .take(16)

// The state attributes of a calendar entity describe its event under way or next to come, in the server's local time.
private fun JsonObject.toEvent(zone: ZoneId): CalendarEvent? {
    val title = string("message")
    val start = localTime("start_time", zone)
    val end = localTime("end_time", zone)
    return if (title == null || start == null || end == null) {
        null
    } else {
        CalendarEvent(title = title, start = start, end = end, isAllDay = boolean("all_day") == true)
    }
}

private fun JsonObject.localTime(key: String, zone: ZoneId): Long? {
    val time =
        try {
            string(key)?.let { LocalDateTime.parse(it, LOCAL_TIME) }
        } catch (_: DateTimeParseException) {
            null
        }
    return time?.run { atZone(zone).toInstant().toEpochMilli() }
}

// A time the server writes as ISO 8601 with its offset, in epoch milliseconds.
private fun JsonObject.instant(key: String): Long? =
    try {
        string(key)?.let { OffsetDateTime.parse(it).toInstant().toEpochMilli() }
    } catch (_: DateTimeParseException) {
        null
    }

private fun StateJson.coverPosition(): Int? =
    (attributes.double("current_position") ?: attributes.double("current_valve_position"))?.roundToInt()

/**
 * Whether a state change can change the structure: a control's kind, capabilities, includes, name or unit, or whether a
 * Music Assistant player stands for its speaker, which it does while it is available.
 */
internal fun isStructuralChange(old: StateJson, new: StateJson): Boolean =
    STRUCTURAL_ATTRIBUTES.any { old.attributes[it] != new.attributes[it] } ||
        (old.isAssistantPlayer || new.isAssistantPlayer) && (old.state == UNAVAILABLE) != (new.state == UNAVAILABLE)

// Music Assistant's players report their kind, but only while they are available.
private val StateJson.isAssistantPlayer: Boolean get() = "mass_player_type" in attributes

internal fun Source.toWeather(control: ControlId?, previous: Weather?): Weather? {
    val state = control?.let { states[it.value] } ?: return null
    val old = previous?.takeIf { it.control == control }
    return Weather(
        control = control,
        condition = conditions[state.state],
        temperature = state.attributes.double("temperature"),
        temperatureUnit = state.attributes.string("temperature_unit"),
        daily = forecasts[DAILY]?.mapNotNull { it.toForecast() } ?: old?.daily.orEmpty(),
        hourly = forecasts[HOURLY]?.mapNotNull { it.toForecast() } ?: old?.hourly.orEmpty(),
        humidity = state.attributes.double("humidity"),
        windSpeed = state.attributes.double("wind_speed"),
        windSpeedUnit = state.attributes.string("wind_speed_unit"),
        precipitationUnit = state.attributes.string("precipitation_unit"),
        cloudCoverage = state.attributes.double("cloud_coverage"),
    )
}

private fun ForecastJson.toForecast(): Forecast? =
    try {
        Forecast(
            time = OffsetDateTime.parse(datetime).toInstant().toEpochMilli(),
            condition = condition?.let(conditions::get),
            temperature = temperature,
            lowTemperature = templow,
            precipitationChance = precipitationProbability,
            precipitation = precipitation,
        )
    } catch (_: DateTimeParseException) {
        null
    }

/**
 * The history of [control] since [from]: a thermostat's states with their attributes, which hold its current
 * temperature, else the bare states.
 */
internal fun historyMessage(id: Int, control: ControlId, from: Instant): HistoryDuringPeriodMessage =
    HistoryDuringPeriodMessage(
        id = id,
        startTime = from.toString(),
        entityIds = listOf(control.value),
        minimalResponse = true,
        noAttributes = control.domain !in THERMOSTAT_DOMAINS,
    )

/**
 * What [control] measured, oldest first, from the answer to [historyMessage]: a thermostat's current temperature, else
 * its state as a number.
 */
internal fun JsonElement.toReadings(control: ControlId): List<Reading> {
    val states = (this as? JsonObject)?.get(control.value) ?: return emptyList()
    val isThermostat = control.domain in THERMOSTAT_DOMAINS
    return protocolJson.decodeFromJsonElement<List<HistoryStateJson>>(states).map { state ->
        val value = if (isThermostat) state.a?.double("current_temperature") else state.s.toDoubleOrNull()
        Reading(time = (state.lu * MILLIS_PER_SECOND).toLong(), value = value)
    }
}

/** The `call_service` messages for a command: one per domain, since a service belongs to one domain. */
internal fun Command.toCalls(firstKey: Long): List<Call> =
    controls.groupBy { it.domain }.entries.mapIndexed { index, (domain, targets) ->
        val (callDomain, service) = service(domain)
        Call(
            key = firstKey + index,
            domain = callDomain,
            service = service,
            data = serviceData(),
            targets = targets,
            command = this,
        )
    }

internal fun Call.toMessage(id: Int): CallServiceMessage =
    CallServiceMessage(
        id = id,
        domain = domain,
        service = service,
        serviceData = data,
        target = TargetJson(targets.map { it.value }),
    )

private fun Command.service(domain: String): Pair<String, String> =
    when (this) {
        is Command.TurnOn -> (if (domain in TURN_ON_DOMAINS) domain else "homeassistant") to "turn_on"
        is Command.TurnOff -> (if (domain in TURN_ON_DOMAINS) domain else "homeassistant") to "turn_off"
        is Command.SetBrightness, is Command.SetColour, is Command.SetColourTemperature -> "light" to "turn_on"
        is Command.SetPosition -> domain to "set_${domain}_position"
        is Command.Open -> domain to if (domain == "lock") "open" else "open_$domain"
        is Command.Close -> domain to "close_$domain"
        is Command.Stop -> domain to "stop_$domain"
        is Command.Lock -> domain to "lock"
        is Command.Unlock -> domain to "unlock"
        is Command.SetTemperature -> domain to "set_temperature"
        is Command.Play -> domain to "media_play"
        is Command.Pause -> domain to "media_pause"
        is Command.Run -> runService(domain)
        is Command.SetClimateMode -> domain to "set_hvac_mode"
        is Command.SetVolume -> domain to "volume_set"
        is Command.StepVolume -> domain to volumeStep(isUp)
        is Command.SetMuted -> domain to "volume_mute"
        is Command.SkipNext -> domain to "media_next_track"
        is Command.SkipPrevious -> domain to "media_previous_track"
        is Command.Seek -> domain to "media_seek"
        is Command.SelectSource -> domain to "select_source"
        is Command.Join -> domain to "join"
        is Command.Unjoin -> domain to "unjoin"
        is Command.Vacuum -> domain to action.service
        is Command.SetFanSpeed -> domain to "set_fan_speed"
        is Command.PressKey -> if (domain == "remote") domain to "send_command" else WEBOS to "button"
    }

private fun volumeStep(isUp: Boolean): String = if (isUp) "volume_up" else "volume_down"

private fun runService(domain: String): Pair<String, String> =
    when (domain) {
        "scene", "script" -> domain to "turn_on"
        "button", "input_button" -> domain to "press"
        else -> "homeassistant" to "turn_on"
    }

private fun Command.serviceData(): JsonObject =
    when (this) {
        is Command.SetBrightness -> data("brightness_pct", JsonPrimitive(brightness))
        is Command.SetColour -> data("hs_color", JsonArray(listOf(colour.hue, colour.saturation).map(::JsonPrimitive)))
        is Command.SetColourTemperature -> data("color_temp_kelvin", JsonPrimitive(colourTemperature))
        is Command.SetPosition -> data("position", JsonPrimitive(position))
        is Command.SetTemperature -> data("temperature", JsonPrimitive(temperature))
        is Command.Lock -> code?.let { data("code", JsonPrimitive(it)) } ?: NO_DATA
        is Command.Unlock -> code?.let { data("code", JsonPrimitive(it)) } ?: NO_DATA
        is Command.SetClimateMode -> data("hvac_mode", JsonPrimitive(mode.wireName))
        is Command.SetVolume -> data("volume_level", JsonPrimitive(volume))
        is Command.Seek -> data("seek_position", JsonPrimitive(position))
        is Command.SetMuted -> data("is_volume_muted", JsonPrimitive(isMuted))
        is Command.SelectSource -> data("source", JsonPrimitive(source))
        is Command.Join -> data("group_members", JsonArray(members.map { JsonPrimitive(it.value) }))
        is Command.PressKey -> keyData()
        is Command.TurnOn, is Command.TurnOff, is Command.Open, is Command.Close, is Command.Stop -> NO_DATA
        is Command.Play, is Command.Pause, is Command.Run, is Command.SkipNext, is Command.SkipPrevious -> NO_DATA
        is Command.SetFanSpeed -> data("fan_speed", JsonPrimitive(speed))
        is Command.Unjoin, is Command.StepVolume, is Command.Vacuum -> NO_DATA
    }

private fun Command.PressKey.keyData(): JsonObject {
    val name = remote.names[key] ?: return NO_DATA
    return data(if (remote.control.domain == "remote") "command" else "button", JsonPrimitive(name))
}

private fun data(key: String, value: JsonElement): JsonObject = JsonObject(mapOf(key to value))

/** A server from one announcement (the zeroconf TXT record); null without a `uuid`. */
internal fun Announcement.toServer(): Server? {
    val id = text("uuid") ?: return null
    val external = text("external_url")?.let(Address::fromUrl)
    return Server(
        id = ServerId(id),
        homeName = text("location_name").orEmpty(),
        internalAddress = text("internal_url")?.let(Address::fromUrl),
        externalAddresses = listOfNotNull(external?.takeIf { it.isHttps }),
    )
}

internal fun Announcement.text(key: String): String? = properties[key]?.toString(Charsets.UTF_8)

/** The internal address and the external ones (configured, then cloud); http only where it is local. */
internal fun NetworkUrlJson.toAddresses(): Pair<Address?, List<Address>> {
    val externals = listOfNotNull(external, cloud).mapNotNull(::reachableAddress)
    return internal?.let(::reachableAddress) to externals.distinct()
}

private fun reachableAddress(url: String): Address? = Address.fromUrl(url)?.takeIf { it.isHttps || it.isLocal }

internal fun ConfigJson.hasUsagePrediction(): Boolean = "usage_prediction" in components

/** A local-only user's `get_config` lacks the key `external_url` (`websocket_api/commands.py`). */
internal fun isLocalOnly(config: JsonObject): Boolean = "external_url" !in config

internal fun JsonElement.toConfig(): ConfigJson = protocolJson.decodeFromJsonElement(this)

internal val ControlId.domain: String get() = value.substringBefore('.')

private val String.isAuxiliaryDomain: Boolean get() = this in HIDDEN_DOMAINS || this in LEFT_OUT_DOMAINS

private fun JsonObject.hasFeature(flags: Long): Boolean =
    ((get("supported_features") as? JsonPrimitive)?.longOrNull ?: 0) and flags != 0L

internal fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

private fun JsonObject.double(key: String): Double? = (get(key) as? JsonPrimitive)?.doubleOrNull

private fun JsonObject.boolean(key: String): Boolean? = (get(key) as? JsonPrimitive)?.booleanOrNull

private fun JsonObject.strings(key: String): List<String> =
    (get(key) as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }

private fun JsonObject.numbers(key: String): List<Double> =
    (get(key) as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.doubleOrNull }

private val NO_DATA = JsonObject(emptyMap())

private val cardTypes =
    mapOf(
        "light" to CardType.Light,
        "switch" to CardType.Switch,
        "input_boolean" to CardType.Switch,
        "cover" to CardType.Cover,
        "valve" to CardType.Cover,
        "media_player" to CardType.Media,
        "scene" to CardType.Scene,
        "script" to CardType.Scene,
        "sensor" to CardType.Sensor,
        "binary_sensor" to CardType.Detector,
        "lock" to CardType.Lock,
        "camera" to CardType.Camera,
        "vacuum" to CardType.Vacuum,
    )

private val Enum<*>.wireName: String get() = name.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), "_").lowercase()

private val kinds: Map<String, ControlKind> = ControlKind.entries.associateBy { it.wireName }
private val climateModes: Map<String, ClimateMode> = ClimateMode.entries.associateBy { it.wireName }
private val climateActions: Map<String, ClimateAction> = ClimateAction.entries.associateBy { it.wireName }

// Each integration's names of the keys, in the order of RemoteKey, as its remote.send_command passes them on: the
// key codes of androidtvremote2, the remote_control methods of pyatv (menu is Apple TV's back), the keys of rokuecp
// and samsungtvws, the IRCC names of Bravia TVs, the JointSpace keys of Philips TVs. LG webOS takes webostv.button
// with the buttons of aiowebostv. The keys for volume, mute and play follow apart, as far as an integration has them,
// so that a remote has them where its TV's player does not. An integration not listed here gets no keys.
private val remoteKeys: Map<String, Map<RemoteKey, String>> =
    mapOf(
        "androidtv_remote" to
            keys(
                "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT", "DPAD_RIGHT", "DPAD_CENTER", "BACK", "HOME", "MENU",
                "CHANNEL_UP", "CHANNEL_DOWN",
            ) + sound("VOLUME_UP", "VOLUME_DOWN", "VOLUME_MUTE", "MEDIA_PLAY_PAUSE"),
        "apple_tv" to
            keys("up", "down", "left", "right", "select", "menu", "home", "top_menu", "channel_up", "channel_down") +
                sound("volume_up", "volume_down", mute = null, playPause = "play_pause"),
        "roku" to
            keys("up", "down", "left", "right", "select", "back", "home", "info", "channel_up", "channel_down") +
                sound("volume_up", "volume_down", "volume_mute", "play"),
        "samsungtv" to
            keys(
                "KEY_UP", "KEY_DOWN", "KEY_LEFT", "KEY_RIGHT", "KEY_ENTER", "KEY_RETURN", "KEY_HOME", "KEY_MENU",
                "KEY_CHUP", "KEY_CHDOWN",
            ) + sound("KEY_VOLUP", "KEY_VOLDOWN", "KEY_MUTE", playPause = null),
        "braviatv" to
            keys("Up", "Down", "Left", "Right", "Confirm", "Return", "Home", "ActionMenu", "ChannelUp", "ChannelDown") +
                sound("VolumeUp", "VolumeDown", "Mute", playPause = null),
        "philips_js" to
            keys(
                "CursorUp", "CursorDown", "CursorLeft", "CursorRight", "Confirm", "Back", "Home", "Options",
                "ChannelStepUp", "ChannelStepDown",
            ) + sound("VolumeUp", "VolumeDown", "Mute", "PlayPause"),
        "simulated" to
            keys("up", "down", "left", "right", "select", "back", "home", "menu", "channel_up", "channel_down") +
                sound("volume_up", "volume_down", "mute", "play_pause"),
    )
private val webOsButtons =
    keys("UP", "DOWN", "LEFT", "RIGHT", "ENTER", "BACK", "HOME", "MENU", "CHANNELUP", "CHANNELDOWN") +
        sound("VOLUMEUP", "VOLUMEDOWN", "MUTE", playPause = null)
private const val WEBOS = "webostv"
private const val SQUEEZEBOX = "squeezebox"
private const val MUSIC_ASSISTANT = "music_assistant"

// The unique ids of the displays Music Assistant adds as players, which are no speakers.
private const val DISPLAY = "dashboard:"
private const val UNAVAILABLE = "unavailable"
private const val MAC_DIGITS = 12
private const val HEX_DIGITS = "0123456789abcdef"

private fun keys(vararg names: String): Map<RemoteKey, String> = RemoteKey.entries.zip(names).toMap()

// The names of an integration's keys for the sound and play, each null where it has none.
private fun sound(up: String, down: String, mute: String?, playPause: String?): Map<RemoteKey, String> =
    listOfNotNull(
        RemoteKey.VolumeUp to up,
        RemoteKey.VolumeDown to down,
        mute?.let { RemoteKey.Mute to it },
        playPause?.let { RemoteKey.PlayPause to it },
    ).toMap()

private val conditions: Map<String, WeatherCondition> =
    mapOf(
        "clear-night" to WeatherCondition.ClearNight,
        "cloudy" to WeatherCondition.Cloudy,
        "exceptional" to WeatherCondition.Exceptional,
        "fog" to WeatherCondition.Fog,
        "hail" to WeatherCondition.Hail,
        "lightning" to WeatherCondition.Lightning,
        "lightning-rainy" to WeatherCondition.LightningRainy,
        "partlycloudy" to WeatherCondition.PartlyCloudy,
        "pouring" to WeatherCondition.Pouring,
        "rainy" to WeatherCondition.Rainy,
        "snowy" to WeatherCondition.Snowy,
        "snowy-rainy" to WeatherCondition.SnowyRainy,
        "sunny" to WeatherCondition.Sunny,
        "windy" to WeatherCondition.Windy,
        "windy-variant" to WeatherCondition.WindyVariant,
    )

private val coverPhases =
    mapOf(
        "open" to CoverPhase.Open,
        "closed" to CoverPhase.Closed,
        "opening" to CoverPhase.Opening,
        "closing" to CoverPhase.Closing,
    )

private val lockPhases =
    mapOf(
        "locked" to LockPhase.Locked,
        "unlocked" to LockPhase.Unlocked,
        "locking" to LockPhase.Locking,
        "unlocking" to LockPhase.Unlocking,
        "jammed" to LockPhase.Jammed,
        "open" to LockPhase.Open,
        "opening" to LockPhase.Opening,
    )

// A vacuum of old reported on while it cleaned and off while it did not, as Home Assistant's own frontend still reads.
private val vacuumPhases =
    mapOf(
        "cleaning" to VacuumPhase.Cleaning,
        "on" to VacuumPhase.Cleaning,
        "docked" to VacuumPhase.Docked,
        "idle" to VacuumPhase.Idle,
        "off" to VacuumPhase.Idle,
        "paused" to VacuumPhase.Paused,
        "returning" to VacuumPhase.Returning,
        "error" to VacuumPhase.Error,
    )

private val mediaPhases =
    mapOf(
        "off" to MediaPhase.Off,
        "standby" to MediaPhase.Off,
        "on" to MediaPhase.Idle,
        "idle" to MediaPhase.Idle,
        "buffering" to MediaPhase.Idle,
        "playing" to MediaPhase.Playing,
        "paused" to MediaPhase.Paused,
    )

// Scenes and buttons report when they last ran, or unknown before their first run; neither is a fault.
private val VALUE_DOMAINS = setOf("scene", "button", "input_button")
private val SWITCH_DOMAINS = setOf("switch", "input_boolean", "fan", "siren", "humidifier", "remote", "script")
private val TURN_ON_DOMAINS =
    setOf("light", "switch", "input_boolean", "fan", "siren", "humidifier", "remote", "media_player", "climate")
private val GROUPED_DOMAINS = setOf("light", "switch", "cover")
private val THERMOSTAT_DOMAINS = setOf("climate", "water_heater")
private val AUXILIARY_CATEGORIES = setOf("config", "diagnostic")
private val AUXILIARY_PLATFORMS = setOf("backup", "mobile_app")

// The frontend's HIDE_DOMAIN without script, plus its ASSIST_ENTITIES.
private val HIDDEN_DOMAINS =
    setOf(
        "ai_task", "automation", "configurator", "device_tracker", "event", "geo_location", "notify",
        "persistent_notification", "sun", "tag", "todo", "zone", "assist_satellite", "conversation", "stt", "tts",
    )

// Domains the app does not show on cards. Old-style groups only give includes; weather has its own place.
private val LEFT_OUT_DOMAINS =
    setOf(
        "update", "person", "image", "calendar", "wake_word", "text", "date", "time", "datetime", "input_text",
        "input_datetime", "group", "weather",
    )

private val MAIN_DOMAINS =
    listOf(
        "lock", "climate", "water_heater", "cover", "valve", "light", "fan", "humidifier", "media_player", "vacuum",
        "lawn_mower", "alarm_control_panel", "camera", "switch", "input_boolean", "siren", "remote", "scene", "script",
        "select", "number", "button", "binary_sensor", "sensor",
    )
private val MAIN_DETECTOR_KINDS =
    setOf(
        ControlKind.Door, ControlKind.Window, ControlKind.GarageDoor, ControlKind.Opening, ControlKind.Motion,
        ControlKind.Occupancy, ControlKind.Presence, ControlKind.Moisture, ControlKind.Smoke, ControlKind.Gas,
        ControlKind.CarbonMonoxide, ControlKind.Safety,
    )
private val MAIN_SENSOR_KINDS =
    listOf(
        ControlKind.Temperature,
        ControlKind.Humidity,
        ControlKind.CarbonDioxide,
        ControlKind.Pm25,
        ControlKind.Illuminance,
        ControlKind.Enum,
        ControlKind.Pressure,
    )
private const val MAIN_DOMAIN_STEP = 100

private val COLOUR_MODES = setOf("hs", "xy", "rgb", "rgbw", "rgbww")
private const val COLOUR_TEMPERATURE_MODE = "color_temp"
private val STRUCTURAL_ATTRIBUTES =
    listOf(
        "friendly_name",
        "device_class",
        "options",
        "supported_color_modes",
        "supported_features",
        "entity_id",
        "unit_of_measurement",
        "min_color_temp_kelvin",
        "max_color_temp_kelvin",
        "hvac_modes",
        "mass_player_type",
    )

// ClimateEntityFeature TARGET_TEMPERATURE and TARGET_TEMPERATURE_RANGE, WaterHeaterEntityFeature TARGET_TEMPERATURE,
// CoverEntityFeature SET_POSITION and the three tilt features, ValveEntityFeature SET_POSITION.
private const val CLIMATE_TARGET_TEMPERATURES = 3L
private const val WATER_HEATER_TARGET = 1L
private const val COVER_POSITION = 4L
private const val COVER_TILT = 16L or 32L or 128L
private const val VALVE_POSITION = 4L

// MediaPlayerEntityFeature.
private const val MEDIA_PAUSE = 1L
private const val MEDIA_SEEK = 2L
private const val MEDIA_VOLUME_SET = 4L
private const val MEDIA_VOLUME_MUTE = 8L
private const val MEDIA_PREVIOUS_TRACK = 16L
private const val MEDIA_NEXT_TRACK = 32L
private const val MEDIA_TURN_ON = 128L
private const val MEDIA_TURN_OFF = 256L
private const val MEDIA_VOLUME_STEP = 1024L
private const val MEDIA_SELECT_SOURCE = 2048L
private const val MEDIA_PLAY = 16_384L
private const val MEDIA_GROUPING = 524_288L

// VacuumEntityFeature, the flag of each action.
private val vacuumFeatures =
    mapOf(
        VacuumAction.Start to 8192L,
        VacuumAction.Pause to 4L,
        VacuumAction.Stop to 8L,
        VacuumAction.ReturnHome to 16L,
        VacuumAction.Locate to 512L,
        VacuumAction.CleanSpot to 1024L,
    )
private const val VACUUM_FAN_SPEED = 32L

private val LOCAL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")

private const val FULL_BRIGHTNESS = 255.0
private const val MILLIS_PER_SECOND = 1000
private const val FULL = 100
internal const val DAILY = "daily"
internal const val HOURLY = "hourly"
