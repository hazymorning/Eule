package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/** A rewrite of the recorded results of one command, by the command's fixture name. */
public typealias Rewrite = (command: String, records: JsonElement) -> JsonElement

/**
 * The home [instance] recorded, after [rewrite]: the command results are read from the classpath resources
 * `/<instance>/<command>.json`, so `:layout`'s tests can say in the app's terms what differs from the recording.
 */
public fun recordedHome(instance: String, rewrite: Rewrite = { _, records -> records }): Home =
    recordedHome { command -> rewrite(command, records(instance, command)).toString() }

/**
 * The device named [name] is in [room] instead, and named [newName], and so are its controls that Home Assistant names
 * after it: their friendly names start with the new name where they started with the old.
 */
public fun deviceMoved(name: String, room: String?, newName: String = name): Rewrite =
    devices(name) { device -> JsonObject(device + mapOf("area_id" to room.json, "name" to newName.json)) } then
        friendlyNames { friendly ->
            val isAfterDevice = friendly == name || friendly.startsWith("$name ")
            if (isAfterDevice) newName + friendly.drop(name.length) else friendly
        }

/** The server knows no rooms, and neither devices nor controls are in one. */
public val withoutRooms: Rewrite = { command, records ->
    when (command) {
        "area_registry_list" -> JsonArray(emptyList())
        DEVICES, "entity_registry_list" -> JsonArray(records.objects().map(::withoutRoom))
        else -> records
    }
}

public infix fun Rewrite.then(next: Rewrite): Rewrite = { command, records -> next(command, this(command, records)) }

private fun devices(name: String, change: (JsonObject) -> JsonObject): Rewrite =
    { command, records ->
        if (command != DEVICES) {
            records
        } else {
            JsonArray(records.objects().map { device -> if (device.text("name") == name) change(device) else device })
        }
    }

private fun friendlyNames(rename: (String) -> String): Rewrite =
    { command, records ->
        if (command != STATES) {
            records
        } else {
            JsonArray(records.objects().map { state -> state.withFriendlyName(rename) })
        }
    }

private fun JsonObject.withFriendlyName(rename: (String) -> String): JsonObject {
    val attributes = getValue("attributes").jsonObject
    val name = attributes.text("friendly_name") ?: return this
    return JsonObject(this + ("attributes" to JsonObject(attributes + ("friendly_name" to rename(name).json))))
}

private fun records(instance: String, command: String): JsonElement {
    val resource = checkNotNull(Home::class.java.getResource("/$instance/$command.json")) { "No $instance/$command" }
    return Json.parseToJsonElement(resource.readText())
}

private fun JsonElement.objects(): List<JsonObject> = (this as JsonArray).map { it.jsonObject }

private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

// A registry entry in no area, and so, where Home Assistant tells it, named after its device (a device after the device
// it is part of) instead of standing apart in an area of its own.
private fun withoutRoom(record: JsonObject): JsonObject {
    val owner = record.text("device_id")?.let { "device" } ?: record.text("parent_device_id")?.let { "parent_device" }
    val named = if (record.text("next_name_part") == "area") mapOf("next_name_part" to owner.json) else emptyMap()
    return JsonObject(record + ("area_id" to JsonNull) + named)
}

private val String?.json: JsonElement get() = this?.let(::JsonPrimitive) ?: JsonNull

private const val DEVICES = "device_registry_list"
private const val STATES = "get_states"
