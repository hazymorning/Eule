package io.github.hazymorning.malu.ha

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import java.time.Instant

val HaJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    encodeDefaults = true
}

private val NoAttributes = JsonObject(emptyMap())

@Serializable
data class EntityState(
    @SerialName("entity_id") val entityId: String,
    val state: String,
    val attributes: JsonObject = NoAttributes,
    @SerialName("last_changed") val lastChanged: String? = null,
    @SerialName("last_updated") val lastUpdated: String? = null,
) {
    val domain: String get() = entityId.substringBefore('.')
    val friendlyName: String get() = attribute("friendly_name") ?: entityId

    fun attribute(name: String): String? = (attributes[name] as? JsonPrimitive)?.contentOrNull

    /**
     * This entity as the phone may keep it for the next start: where a person, a tracker or a zone such as home is
     * stays in memory, as do the address a phone's location is turned into, with all the phone tells along with it,
     * and the token a camera's picture is read with. Only their values go; the names stay.
     */
    fun forStorage(): EntityState {
        if (attributes.keys.none(::hidden)) return this
        // Next to the address, the phone apps tell the place's phone number and website, or the zones the phone is in.
        val address = givesAddress()
        fun kept(name: String) = !hidden(name) && (!address || name in DESCRIBING)
        return copy(
            state = if (address) "" else state,
            attributes = JsonObject(attributes.mapValues { (name, value) -> if (kept(name)) value else JsonNull }),
        )
    }

    /**
     * This entity as the stored catalog keeps it, for completion, the examples and the AI template: what it is, what it
     * can do and the names of its other attributes, with no value and no time of change. A person, a tracker or a zone
     * keeps no state, nor does a sensor whose state is not a number, as it may name the Wi-Fi a phone is on or a time;
     * that Home Assistant has no state for an entity stays, as the examples leave such entities out.
     */
    fun forCatalog(): EntityState = copy(
        state = when {
            state == UNAVAILABLE || state == UNKNOWN -> state
            domain in PLACES || givesAddress() -> ""
            domain == "sensor" && state.toDoubleOrNull() == null -> ""
            else -> state
        },
        attributes = JsonObject(attributes.mapValues { (name, value) -> if (name in DESCRIBING) value else JsonNull }),
        lastChanged = null,
        lastUpdated = null,
    )

    private fun hidden(name: String): Boolean =
        spelled(name) in WHEREABOUTS || name == TOKEN || name == PICTURE && TOKEN in attributes

    /** A sensor with parts of an address, such as a phone's geocoded location, gives the whole address as its state. */
    private fun givesAddress(): Boolean = attributes.keys.any { spelled(it) in ADDRESS }
}

/**
 * Attributes that tell where someone is: coordinates, and the address a phone's location is turned into, by the names
 * the mobile apps give its parts.
 */
private val WHEREABOUTS = setOf(
    "latitude", "longitude", "gps_accuracy", "altitude", "vertical_accuracy", "course", "speed", "location", "name",
    "address", "street", "city", "country", "locality", "sub_locality", "thoroughfare", "sub_thoroughfare", "premises",
    "postal_code", "administrative_area", "sub_administrative_area", "iso_country_code", "areas_of_interest",
    "inland_water", "ocean",
)

/** The parts of a WHEREABOUTS address that nothing but an address has. */
private val ADDRESS = setOf(
    "thoroughfare", "sub_thoroughfare", "premises", "postal_code", "sub_locality", "administrative_area",
    "sub_administrative_area", "iso_country_code", "areas_of_interest", "inland_water", "ocean",
)

/** Domains whose state says where someone is. */
private val PLACES = setOf("person", "device_tracker", "zone")

/** States that say nothing but that Home Assistant has no state for an entity; the examples leave such entities out. */
private const val UNAVAILABLE = "unavailable"
private const val UNKNOWN = "unknown"

/** What the stored catalog keeps of the attributes: what completion, the examples and the AI template read of them. */
private val DESCRIBING = setOf(
    "entity_id", "friendly_name", "device_class", "unit_of_measurement", "supported_features", "supported_color_modes",
    "options", "source_list", "hvac_modes", "operation_list",
)

/** A camera's token for its picture, which the picture's address holds as well. */
private const val TOKEN = "access_token"
private const val PICTURE = "entity_picture"

/** An attribute's name as the Android app writes it; the iOS app writes some with capitals and spaces. */
private fun spelled(name: String) = name.lowercase().replace(' ', '_')

/** Home Assistant's own rule for entity IDs; it refuses a whole subscription for one ID that breaks it. */
val EntityIdPattern = Regex("^(?!.+__)(?!_)[0-9a-z_]+(?<!_)\\.(?!_)[0-9a-z_]+(?<!_)$")

/**
 * Applies the compact messages of Home Assistant's `subscribe_entities`: `a` adds whole entities, `c` changes
 * parts of them (`+` sets, `-` removes attributes) and `r` removes them.
 */
internal object CompactStates {
    fun added(id: String, compact: JsonObject): EntityState {
        val changed = timestamp(compact["lc"])
        return EntityState(
            entityId = id,
            state = (compact["s"] as? JsonPrimitive)?.contentOrNull ?: "unknown",
            attributes = compact["a"] as? JsonObject ?: NoAttributes,
            lastChanged = changed,
            lastUpdated = timestamp(compact["lu"]) ?: changed,
        )
    }

    fun changed(old: EntityState, diff: JsonObject): EntityState {
        var next = old
        val plus = diff["+"] as? JsonObject
        val minus = diff["-"] as? JsonObject
        if (plus != null) {
            (plus["s"] as? JsonPrimitive)?.contentOrNull?.let { next = next.copy(state = it) }
            val changedAt = timestamp(plus["lc"])
            if (changedAt != null) next = next.copy(lastChanged = changedAt, lastUpdated = changedAt)
            else timestamp(plus["lu"])?.let { next = next.copy(lastUpdated = it) }
            (plus["a"] as? JsonObject)?.let { next = next.copy(attributes = JsonObject(next.attributes + it)) }
        }
        val removed = (minus?.get("a") as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        if (!removed.isNullOrEmpty()) next = next.copy(attributes = JsonObject(next.attributes - removed.toSet()))
        return next
    }

    private fun timestamp(value: JsonElement?): String? {
        val seconds = (value as? JsonPrimitive)?.doubleOrNull ?: return null
        return Instant.ofEpochMilli((seconds * 1000).toLong()).toString()
    }
}
