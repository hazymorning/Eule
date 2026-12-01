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

/** The device named [name] is gone, with its controls. */
public fun withoutDevice(instance: String, name: String): Rewrite {
    val id = records(instance, DEVICES).objects().single { it.text("name") == name }.text("id")
    return { command, records ->
        when (command) {
            DEVICES -> JsonArray(records.objects().filter { it.text("id") != id })
            "entity_registry_list" -> JsonArray(records.objects().filter { it.text("device_id") != id })
            else -> records
        }
    }
}

/** The device named [name] is in [room] instead, and named [newName]. */
public fun deviceMoved(name: String, room: String?, newName: String = name): Rewrite =
    devices(name) { device -> JsonObject(device + mapOf("area_id" to room.json, "name" to newName.json)) }

/** The device named [name] is linked to the device named [other]: it carries [other]'s identifiers too. */
public fun devicesLinked(instance: String, name: String, other: String): Rewrite {
    val shared = records(instance, DEVICES).objects().single { it.text("name") == other }.list(IDENTIFIERS)
    return devices(name) { device ->
        val identifiers = JsonArray(device.list(IDENTIFIERS) + shared)
        JsonObject(device + (IDENTIFIERS to identifiers))
    }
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

private fun records(instance: String, command: String): JsonElement {
    val resource = checkNotNull(Home::class.java.getResource("/$instance/$command.json")) { "No $instance/$command" }
    return Json.parseToJsonElement(resource.readText())
}

private fun JsonElement.objects(): List<JsonObject> = (this as JsonArray).map { it.jsonObject }

private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

private fun JsonObject.list(key: String): JsonArray = getValue(key) as JsonArray

private fun withoutRoom(record: JsonObject) = JsonObject(record + ("area_id" to JsonNull))

private val String?.json: JsonElement get() = this?.let(::JsonPrimitive) ?: JsonNull

private const val DEVICES = "device_registry_list"
private const val IDENTIFIERS = "identifiers"
