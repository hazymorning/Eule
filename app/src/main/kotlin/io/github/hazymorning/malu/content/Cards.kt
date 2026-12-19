package io.github.hazymorning.malu.content

import android.content.Context
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.ha.EntityState
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/**
 * The cards of the Malu style, for the example dashboard and the card picker. Names are written into the markup, so
 * that a module reads as it shows.
 */
object Cards {
    class Texts(val string: (Int) -> String) {
        constructor(context: Context) : this(context::getString)

        val volume: String get() = string(R.string.example_volume)
    }

    /** With [where] the tile is a favorite that names the place it comes from; its more-info view also shows [info]. */
    fun tile(
        entity: EntityState,
        name: String,
        wide: Boolean = false,
        where: String? = null,
        info: List<EntityState> = emptyList(),
    ): String {
        val id = entity.entityId
        val action = actionOf(entity)
        val dims = entity.domain == "light" && entity.dims()
        val attributes = buildList {
            if (where != null) {
                add("data-fav" to id)
                add("data-where" to where)
            }
            add("data-entity" to id)
            if (action != null) add("data-action" to action) else add("data-info" to ids(info).ifEmpty { null })
            if (dims) add("data-drag" to "light")
            // A list with open items stands out.
            if (entity.domain == "todo") {
                add("data-count" to "$id>0")
                add("data-mark" to null)
            }
        }
        return html(
            tag = "button",
            classes = listOfNotNull("tile", "wide".takeIf { wide }, tintOf(entity)),
            attributes = attributes,
            fill = FILL.takeIf { dims },
            icon = iconOf(entity),
            iconAttributes = if (entity.domain == "weather") attr("data-weather", id) else "",
            name = name,
            status = statusOf(entity),
        )
    }

    fun volume(entity: EntityState, label: String): String = html(
        tag = "div",
        classes = listOf("tile", "meter", "media"),
        attributes = listOf(
            "data-entity" to entity.entityId, "data-drag" to "volume", "role" to "slider", "aria-label" to label, "data-info" to null,
        ),
        fill = VOLUME_FILL,
        icon = "volume",
        name = label,
        status = show(entity.entityId, "volume"),
    )

    /** A tile that has [player] play from its Bluetooth [source], marked while it does. */
    fun source(player: EntityState, source: String, status: String): String = html(
        tag = "button",
        classes = listOf("tile", "media"),
        attributes = listOf(
            "data-entity" to player.entityId,
            "data-action" to "media_player.select_source",
            "data-params" to json("source" to source),
            "data-match" to json("attribute" to "source", "value" to source),
        ),
        icon = "bluetooth",
        name = source,
        status = escape(status),
    )

    /** A row of scenes; with [view], it shows only there. */
    fun scenes(scenes: List<Pair<EntityState, String>>, view: String? = null): String =
        scenes.joinToString("\n", "<div class=\"scenes\" data-scenes${view?.let { attr("data-in", it) }.orEmpty()}>\n", "\n</div>") { (scene, name) ->
            "  <button class=\"scene\"${attr("data-entity", scene.entityId)} data-action=\"scene.turn_on\">" +
                "<span class=\"dot\"${attr("data-tone", tone(scene.entityId).toString())}></span><span class=\"label\">${escape(name)}</span></button>"
        }

    fun camera(entity: EntityState, name: String): String =
        "<figure class=\"camera\"${attr("data-entity", entity.entityId)}><img${attr("data-camera", entity.entityId)} alt=\"\">" +
            "<figcaption class=\"name\">${escape(name)}</figcaption></figure>"

    fun todo(entity: EntityState): String = "<div class=\"todo\"${attr("data-todo", entity.entityId)} data-most=\"$MOST_ITEMS\"></div>"

    fun grid(tiles: List<String>): String = tiles.joinToString("\n", "<div class=\"grid\">\n", "\n</div>") { "  $it" }

    /** A heading the person types is their own text, as their modules are: a placeholder in it stays live. */
    fun sectionTitle(title: String) = "<div class=\"section-head\"><h2>${markupFree(title)}</h2></div>"

    fun card(entity: EntityState, texts: Texts): String = when (entity.domain) {
        "scene" -> scenes(listOf(entity to entity.friendlyName))
        "camera" -> camera(entity, entity.friendlyName)
        "media_player" -> if (entity.hasVolume()) {
            grid(listOf(tile(entity, entity.friendlyName), volume(entity, texts.volume)))
        } else {
            grid(listOf(tile(entity, entity.friendlyName, wide = true)))
        }
        else -> grid(listOf(tile(entity, entity.friendlyName, wide = true)))
    }

    fun inViews(html: String, views: List<String>): String {
        val tag = firstTag(html) ?: return html
        val at = tag.range.first + 1 + tag.groupValues[1].length
        return html.substring(0, at) + attr("data-view", views.joinToString(" ")) + html.substring(at)
    }

    fun viewsOf(html: String): List<String> {
        val tag = firstTag(html) ?: return emptyList()
        val views = Regex("""\sdata-view="([^"]*)"""").find(tag.groupValues[2])?.groupValues?.get(1) ?: return emptyList()
        return views.split(' ').filter { it.isNotEmpty() }
    }

    private fun firstTag(html: String): MatchResult? {
        val uncommented = html.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)) { " ".repeat(it.value.length) }
        return Regex("""<([a-zA-Z][\w-]*)([^>]*)>""").find(uncommented)
    }

    /** The live value of an entity, or of one of its attributes as in `light.desk:brightness`, in a format of the page. */
    fun show(source: String, format: String) = "<span${attr("data-show", "$source $format")}></span>"

    /** Text from the home, which never becomes markup or a placeholder. */
    fun escape(text: String) = markupFree(text).replace(BRACES, "{\u200B")

    /** An attribute with its value escaped, bare without one; a value with double quotes, such as JSON, goes in single quotes. */
    fun attr(name: String, value: String?): String = when {
        value == null -> " $name"
        '"' in value -> " $name='${escape(value).replace("'", "&#39;")}'"
        else -> " $name=\"${escape(value)}\""
    }

    private fun markupFree(text: String) = text.replace("\u0000", "\uFFFD").replace("&", "&amp;").replace("<", "&lt;")

    /** One of the style's tones, the same for the same [key] every time. */
    fun tone(key: String): Int = Math.floorMod(key.hashCode(), TONES) + 1

    fun EntityState.deviceClass(): String? = attribute("device_class")

    fun EntityState.hasVolume(): Boolean = features() and VOLUME_SET != 0

    fun EntityState.groups(): Boolean = features() and GROUPING != 0

    /** The source a player lists for Bluetooth, if it has one. */
    fun EntityState.bluetooth(): String? = strings("source_list").firstOrNull { it.contains("bluetooth", ignoreCase = true) }

    fun EntityState.isBattery(): Boolean = domain == "sensor" && deviceClass() == "battery"

    /** The entities a group switches along. */
    fun EntityState.members(): List<String> = strings("entity_id")

    /** A light whose color modes are not known yet is taken to dim. */
    private fun EntityState.dims(): Boolean = strings("supported_color_modes").let { modes -> modes.isEmpty() || modes.any { it != "onoff" } }

    private fun EntityState.features(): Int = (attributes["supported_features"] as? JsonPrimitive)?.intOrNull ?: 0

    private fun EntityState.strings(name: String): List<String> =
        (attributes[name] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()

    /** Only what merely switches toggles with a tap; everything else opens its more-info view. */
    private fun actionOf(entity: EntityState): String? =
        if (entity.domain in SWITCHING) "${entity.domain}.toggle" else null

    private fun tintOf(entity: EntityState): String = when (entity.domain) {
        "light" -> "lamp"
        "media_player", "camera", "calendar" -> "media"
        "climate" -> "heat"
        "fan", "humidifier", "weather", "sensor", "binary_sensor" -> "air"
        else -> "life"
    }

    private fun iconOf(entity: EntityState): String = when (entity.domain) {
        "light" -> "bulb"
        "switch" -> "plug"
        "input_boolean" -> "power"
        "automation", "timer" -> "clock"
        "fan" -> "fan"
        "cover" -> "blinds"
        "lock" -> "lock"
        "vacuum" -> "vacuum"
        "humidifier" -> "drop"
        "script" -> "play"
        "climate" -> "heat"
        "media_player" -> if (entity.deviceClass() == "tv") "tv" else "speaker"
        "person" -> "person"
        "weather" -> "cloud"
        "calendar" -> "calendar"
        "camera" -> "camera"
        "todo" -> "list"
        "sensor" -> when (entity.deviceClass()) {
            "temperature" -> "heat"
            "humidity", "moisture" -> "drop"
            "battery" -> "battery"
            else -> "gauge"
        }
        "binary_sensor" -> when (entity.deviceClass()) {
            "window" -> "window"
            "door", "garage_door", "opening" -> "door"
            "motion", "occupancy", "presence" -> "motion"
            else -> "dots"
        }
        else -> "dots"
    }

    private fun statusOf(entity: EntityState): String {
        val id = entity.entityId
        return when (entity.domain) {
            "light", "fan", "cover", "vacuum", "weather", "timer" -> show(id, entity.domain)
            "media_player" -> show(id, "media")
            "climate" -> show(id, "heating")
            "script" -> show("$id:last_triggered", "last")
            "calendar" -> show(id, "event")
            "todo" -> show(id, "todo")
            "sensor", "number", "input_number" -> show(id, formatOf(entity))
            "binary_sensor" -> show(id, if (entity.deviceClass() in OPENINGS) "opening" else "binary")
            "input_select", "select", "counter" -> show(id, "raw")
            else -> show(id, "state")
        }
    }

    private fun formatOf(entity: EntityState): String {
        val unit = entity.attribute("unit_of_measurement")
        return when {
            unit == "°C" || unit == "°F" -> "temp"
            unit == "%" -> "pct"
            entity.deviceClass() == "timestamp" -> "when"
            entity.state.toDoubleOrNull() != null || unit != null -> "unit"
            else -> "state"
        }
    }

    private fun ids(entities: List<EntityState>) = entities.joinToString(" ") { it.entityId }

    private fun json(vararg pairs: Pair<String, String>) = JsonObject(pairs.associate { (key, value) -> key to JsonPrimitive(value) }).toString()

    private fun html(
        tag: String,
        classes: List<String>,
        attributes: List<Pair<String, String?>>,
        icon: String,
        name: String,
        status: String,
        fill: String? = null,
        iconAttributes: String = "",
    ): String = buildString {
        append('<').append(tag).append(attr("class", classes.joinToString(" ")))
        attributes.forEach { (key, value) -> append(attr(key, value)) }
        append('>').append(fill.orEmpty())
        append("<svg class=\"icon\"").append(iconAttributes).append("><use href=\"#").append(icon).append("\"/></svg>")
        append("<span class=\"text\"><span class=\"name\">").append(escape(name)).append("</span>")
        append("<span class=\"status\">").append(status).append("</span></span></").append(tag).append('>')
    }

    private val BRACES = Regex("""\{(?=\{)""")
    private val SWITCHING = setOf("light", "switch", "input_boolean", "automation")
    val OPENINGS = setOf("door", "window", "opening", "garage_door")
    private const val VOLUME_SET = 4
    private const val GROUPING = 524288
    private const val MOST_ITEMS = 8
    private const val TONES = 6
    private const val FILL = "<span class=\"fill\"></span>"

    /** The page fills a slider from its entity; a volume runs to 1, where the style takes a brightness's 255. */
    const val VOLUME_FILL = "<span class=\"fill\" style=\"--max: 1\"></span>"
}
