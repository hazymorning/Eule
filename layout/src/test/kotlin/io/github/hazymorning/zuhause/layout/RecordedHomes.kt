package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.recordedHome
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import org.w3c.dom.Element
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory

/** A change to the records of one command, by the command's name. */
internal typealias RecordEdit = (command: String, records: JsonElement) -> JsonElement

/** The home [instance] recorded, mapped by the client's own mapping after [edit] changed its records. */
internal fun recorded(instance: String, edit: RecordEdit = { _, records -> records }): Home =
    recordedHome { command -> edit(command, records(instance, command)).toString() }

/** Records of [instance] without the device named [name] and its entities. */
internal fun withoutDevice(instance: String, name: String): RecordEdit {
    val devices = records(instance, "device_registry_list").objects()
    val id = devices.single { it.text("name") == name }.text("id")
    return { command, records ->
        when (command) {
            "device_registry_list" -> JsonArray(records.objects().filter { it.text("id") != id })
            "entity_registry_list" -> JsonArray(records.objects().filter { it.text("device_id") != id })
            else -> records
        }
    }
}

/** Records where the device named [name] is in [area] instead, and named [newName]. */
internal fun deviceMoved(name: String, area: String?, newName: String = name): RecordEdit =
    { command, records ->
        if (command != "device_registry_list") {
            records
        } else {
            val changed = mapOf("area_id" to area.json, "name" to newName.json)
            val moved = { device: JsonObject -> JsonObject(device + changed) }
            JsonArray(records.objects().map { device -> if (device.text("name") == name) moved(device) else device })
        }
    }

/** Records without areas, and without the area of every device and entity. */
internal val withoutAreas: RecordEdit = { command, records ->
    when (command) {
        "area_registry_list" -> JsonArray(emptyList())
        "device_registry_list", "entity_registry_list" -> JsonArray(records.objects().map(::withoutArea))
        else -> records
    }
}

internal infix fun RecordEdit.then(next: RecordEdit): RecordEdit =
    { command, records -> next(command, this(command, records)) }

/** What self-setup gets from the app: the word lists from the app's resources, the specification's starting values. */
internal fun inputFor(home: Home, use: UseRecord = UseRecord()): SetupInput {
    val english = resources("values")
    val german = resources("values-de")
    val local = if (home.language == "de") german else english
    val both = { key: String -> english.getValue(key) + german.getValue(key) }
    val classes = english.keys.mapNotNull(classKey::matchEntire).map { it.groupValues.last() }
    val words =
        classes.map { id ->
            val name = local.getValue("room_word_${id}_name").single()
            val stems = both("room_word_${id}_stems")
            RoomWord(classId = id, name = name, words = both("room_word_${id}_words"), stems = stems)
        }
    val wide = setOf(CardType.Media, CardType.Camera)
    val large = setOf(CardType.Light, CardType.Climate, CardType.Media, CardType.Camera)
    val wideOrSmall = setOf(CardSize.Small, CardSize.Wide)
    val sizes =
        SizeRules(
            generated = CardType.entries.associateWith { if (it in wide) CardSize.Wide else CardSize.Small },
            allowed = CardType.entries.associateWith { if (it in large) CardSize.entries.toSet() else wideOrSmall },
        )
    return SetupInput(
        createdRooms = emptyList(),
        proposal = null,
        use = use,
        roomWords = words,
        leftOutWords = LeftOutWords(words = both("card_left_out_words"), phrases = both("card_left_out_phrases")),
        sizeRules = sizes,
        groupingMinCards = 7,
        favouriteSlots = 4,
    )
}

// Each string and string array of the word resources in one values directory, by name.
private fun resources(directory: String): Map<String, List<String>> {
    val file = File(System.getProperty("resources"), "$directory/room_words.xml")
    val document = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(file)
    val nodes = document.documentElement.childNodes
    val elements = (0 until nodes.length).mapNotNull { nodes.item(it) as? Element }
    return elements.associate { element ->
        val items = element.getElementsByTagName("item")
        val arrayItems = (0 until items.length).map { items.item(it).textContent }
        val values = if (element.tagName == "string") listOf(element.textContent) else arrayItems
        element.getAttribute("name") to values
    }
}

private fun records(instance: String, command: String): JsonElement {
    val resource = checkNotNull(Home::class.java.getResource("/$instance/$command.json"))
    return Json.parseToJsonElement(resource.readText())
}

private fun JsonElement.objects(): List<JsonObject> = (this as JsonArray).map { it.jsonObject }

private fun JsonObject.text(key: String): String? = (get(key) as? JsonPrimitive)?.takeIf { it !is JsonNull }?.content

private fun withoutArea(record: JsonObject) = JsonObject(record + ("area_id" to JsonNull))

private val String?.json: JsonElement get() = this?.let(::JsonPrimitive) ?: JsonNull

private val classKey = Regex("room_word_(.+)_name")
