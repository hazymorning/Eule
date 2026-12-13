package io.github.hazymorning.balm.ha

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.contentOrNull

/** An area of the home; [temperature] and [humidity] are the sensors Home Assistant names for it, if any. */
data class Area(val id: String, val name: String, val temperature: String?, val humidity: String?)

/**
 * The home's areas in the order Home Assistant gives them, and the area of each entity: its own, else its device's.
 * Entities that Home Assistant hides, and those for configuration or diagnostics, belong to none and are [leftOut].
 */
data class Rooms(
    val areas: List<Area> = emptyList(),
    val areaOf: Map<String, String> = emptyMap(),
    val leftOut: Set<String> = emptySet(),
) {
    companion object {
        /** A home whose registries could not be read: no areas, and nothing known to leave out. */
        val NONE = Rooms()

        /**
         * Reads the answers of config/area_registry/list, config/device_registry/list and
         * config/entity_registry/list_for_display. An area or a device's area that the area registry does not know
         * counts as none.
         */
        fun of(areas: JsonElement?, devices: JsonElement?, entities: JsonElement?): Rooms {
            val known = (areas as? JsonArray).orEmpty().mapNotNull { element ->
                val area = element as? JsonObject ?: return@mapNotNull null
                val id = area.text("area_id") ?: return@mapNotNull null
                Area(id, area.text("name") ?: id, area.text("temperature_entity_id"), area.text("humidity_entity_id"))
            }
            val ids = known.mapTo(HashSet()) { it.id }
            val deviceArea = HashMap<String, String>()
            for (element in (devices as? JsonArray).orEmpty()) {
                val device = element as? JsonObject ?: continue
                val area = device.text("area_id")?.takeIf { it in ids } ?: continue
                deviceArea[device.text("id") ?: continue] = area
            }
            val areaOf = HashMap<String, String>()
            val leftOut = HashSet<String>()
            for (element in ((entities as? JsonObject)?.get("entities") as? JsonArray).orEmpty()) {
                val entry = element as? JsonObject ?: continue
                val id = entry.text("ei") ?: continue
                val hidden = (entry["hb"] as? JsonPrimitive)?.booleanOrNull == true
                val category = entry["ec"].let { it != null && it !is JsonNull }
                if (hidden || category) {
                    leftOut += id
                    continue
                }
                val area = entry.text("ai")?.takeIf { it in ids } ?: entry.text("di")?.let(deviceArea::get) ?: continue
                areaOf[id] = area
            }
            return Rooms(known, areaOf, leftOut)
        }
    }
}

private fun JsonObject.text(key: String): String? = (this[key] as? JsonPrimitive)?.contentOrNull?.takeIf { it.isNotBlank() }
