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
import io.github.hazymorning.zuhause.haclient.protocol.NetworkUrlJson
import io.github.hazymorning.zuhause.haclient.protocol.StateJson
import io.github.hazymorning.zuhause.haclient.protocol.TargetJson
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.decodeFromJsonElement
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import java.time.OffsetDateTime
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
    val controls =
        enabled.map { entity -> entity.toControl(states[entity.entityId]) } +
            states.values.filter { it.entityId !in registered }.map { it.toControl() }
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
    )

// An uploaded picture's own file, not the 512 px square the registry names (image_upload's ImageServeView
// serves "original" or a size).
private fun originalImage(picture: String): String =
    if (picture.startsWith(IMAGE_SERVE)) picture.substringBeforeLast('/') + "/original" else picture

private const val IMAGE_SERVE = "/api/image/serve/"

private fun DeviceJson.toDevice(devices: List<DeviceJson>, controls: List<Control>): Device {
    val parent = parentDeviceId?.let { id -> devices.find { it.id == id } }
    return Device(
        id = DeviceId(id),
        name = (nameByUser ?: name).orEmpty().trim(),
        isUserNamed = nameByUser != null,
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

private fun EntityJson.toControl(state: StateJson?): Control {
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
        name = name ?: originalName.orEmpty(),
        isUserNamed = name != null,
        unit = attributes.string("unit_of_measurement"),
    )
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
        name = attributes.string("friendly_name").orEmpty(),
        isUserNamed = false,
        unit = attributes.string("unit_of_measurement"),
    )
}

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
            lightCapabilities(attributes.strings("supported_color_modes"))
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

        else -> {
            Capabilities()
        }
    }

private fun lightCapabilities(modes: List<String>): Capabilities =
    Capabilities(
        canSetBrightness = modes.any { it != "onoff" },
        canSetColour = modes.any { it in COLOUR_MODES },
        canSetColourTemperature = COLOUR_TEMPERATURE_MODE in modes,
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

internal fun StateJson.toControlState(): ControlState {
    val domain = entityId.substringBefore('.')
    return when {
        state == "unavailable" -> ControlState.Unavailable
        domain in VALUE_DOMAINS -> ControlState.Value(state, state.toDoubleOrNull())
        state == "unknown" -> ControlState.Unknown
        else -> toKnownState(domain) ?: ControlState.Unknown
    }
}

private fun StateJson.toKnownState(domain: String): ControlState? =
    when (domain) {
        "light" -> toLightState()
        in SWITCH_DOMAINS -> ControlState.Switch(isOn = state == "on")
        "binary_sensor" -> ControlState.Detector(isDetected = state == "on")
        "climate", "water_heater" -> toClimateState()
        "cover", "valve" -> coverPhases[state]?.let { ControlState.Cover(it, coverPosition()) }
        "lock" -> lockPhases[state]?.let(ControlState::Lock)
        "media_player" -> mediaPhases[state]?.let { ControlState.Media(it, attributes.string("media_title")) }
        else -> ControlState.Value(state, state.toDoubleOrNull())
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

private fun StateJson.toClimateState(): ControlState.Climate =
    ControlState.Climate(
        isOn = state != "off",
        temperature = attributes.double("current_temperature"),
        targetTemperature = attributes.double("temperature"),
    )

private fun StateJson.coverPosition(): Int? =
    (attributes.double("current_position") ?: attributes.double("current_valve_position"))?.roundToInt()

/** Whether a state change can change the structure: a control's kind, capabilities, includes, name or unit. */
internal fun isStructuralChange(old: StateJson, new: StateJson): Boolean =
    STRUCTURAL_ATTRIBUTES.any { old.attributes[it] != new.attributes[it] }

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
        )
    } catch (_: DateTimeParseException) {
        null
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
    }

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
        is Command.TurnOn, is Command.TurnOff, is Command.Open, is Command.Close, is Command.Stop -> NO_DATA
        is Command.Play, is Command.Pause, is Command.Run -> NO_DATA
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

private fun JsonObject.string(key: String): String? = (get(key) as? JsonPrimitive)?.contentOrNull

private fun JsonObject.double(key: String): Double? = (get(key) as? JsonPrimitive)?.doubleOrNull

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
    )

private val kinds: Map<String, ControlKind> =
    ControlKind.entries.associateBy { kind -> kind.name.replace(Regex("(?<=[a-z0-9])(?=[A-Z])"), "_").lowercase() }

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
    )

// ClimateEntityFeature TARGET_TEMPERATURE and TARGET_TEMPERATURE_RANGE, WaterHeaterEntityFeature TARGET_TEMPERATURE,
// CoverEntityFeature SET_POSITION and the three tilt features, ValveEntityFeature SET_POSITION.
private const val CLIMATE_TARGET_TEMPERATURES = 3L
private const val WATER_HEATER_TARGET = 1L
private const val COVER_POSITION = 4L
private const val COVER_TILT = 16L or 32L or 128L
private const val VALVE_POSITION = 4L

private const val FULL_BRIGHTNESS = 255.0
private const val FULL = 100
internal const val DAILY = "daily"
internal const val HOURLY = "hourly"
