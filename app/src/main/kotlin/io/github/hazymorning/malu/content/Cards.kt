package io.github.hazymorning.malu.content

import android.content.Context
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.ha.EntityState
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull

/**
 * The cards of the Malu style, for the example dashboard and the card picker. Names are written into the markup, so
 * that a module reads as it shows; states come live through data-show, which the style's script fills.
 */
object Cards {
    /** Words written into the markup in the app's language; the script translates states itself. */
    class Texts(val string: (Int) -> String) {
        constructor(context: Context) : this(context::getString)

        val volume: String get() = string(R.string.example_volume)
    }

    /**
     * With [where] the tile is a favorite that names the place it comes from; [info] names more entities for its
     * more-info view, such as the sensors of a thermostat's room.
     */
    fun tile(
        entity: EntityState,
        name: String,
        wide: Boolean = false,
        where: String? = null,
        info: List<String> = emptyList(),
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
            if (action != null) add("data-action" to action) else add("data-info" to info.joinToString(" ").ifEmpty { null })
            if (dims) add("data-drag" to "light")
        }
        val (source, format) = statusOf(entity)
        return html(
            tag = "button",
            classes = listOfNotNull("tile", "wide".takeIf { wide }, tintOf(entity)),
            attributes = attributes,
            fill = "--level: {{ $id.brightness }}".takeIf { dims },
            icon = iconOf(entity),
            name = name,
            status = show(source, format),
            iconAttributes = if (entity.domain == "weather") " data-weather=\"$id\"" else "",
        )
    }

    fun volume(entity: EntityState, label: String): String {
        val id = entity.entityId
        return html(
            tag = "div",
            classes = listOf("tile", "meter", "media"),
            attributes = listOf(
                "data-entity" to id, "data-drag" to "volume", "role" to "slider", "aria-label" to label, "data-info" to null,
            ),
            fill = "--level: {{ $id.volume_level }}; --max: 1",
            icon = "volume",
            name = label,
            status = show(id, "volume"),
        )
    }

    /** One tile for several sensors of a room, such as its temperature and humidity. */
    fun readings(sensors: List<EntityState>, name: String): String {
        if (sensors.size == 1) return tile(sensors.single(), name)
        val ids = sensors.map { it.entityId }
        return html(
            tag = "button",
            classes = listOf("tile", "air"),
            attributes = listOf("data-entity" to ids.first(), "data-info" to ids.joinToString(" ")),
            fill = null,
            icon = "drop",
            name = name,
            status = sensors.joinToString(" · ") { show(it.entityId, formatOf(it)) },
        )
    }

    fun scenes(scenes: List<Pair<EntityState, String>>): String {
        val chips = scenes.joinToString("\n") { (scene, name) ->
            val id = scene.entityId
            val tone = SCENE_TONES[Math.floorMod(id.hashCode(), SCENE_TONES.size)]
            "  <button class=\"scene\" data-entity=\"$id\" data-action=\"scene.turn_on\"><span class=\"dot\" style=\"--tone: $tone\"></span>" +
                "<span class=\"label\">${escape(name)}</span></button>"
        }
        return "<div class=\"scenes\" data-scenes>\n$chips\n</div>"
    }

    fun camera(entity: EntityState, name: String): String {
        val id = entity.entityId
        return "<figure class=\"camera\" data-entity=\"$id\"><img data-camera=\"$id\" alt=\"\">" +
            "<figcaption class=\"name\">${escape(name)}</figcaption></figure>"
    }

    /** An empty holder that the script fills with the list's items. */
    fun todo(entity: EntityState): String = "<div class=\"todo\" data-todo=\"${entity.entityId}\" data-most=\"$MOST_ITEMS\"></div>"

    fun grid(tiles: List<String>): String = tiles.joinToString("\n", "<div class=\"grid\">\n", "\n</div>") { "  $it" }

    /** A heading the person types is their own text, as their modules are: a placeholder in it stays live. */
    fun sectionTitle(title: String) = "<div class=\"section-head\"><h2>${markupFree(title)}</h2></div>"

    /** The card that the card picker adds for [entity]. */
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

    /** Limits a module to [views]; the first element of its HTML names them. */
    fun inViews(html: String, views: List<String>): String {
        val tag = firstTag(html) ?: return html
        val at = tag.range.first + 1 + tag.groupValues[1].length
        return html.substring(0, at) + " data-view=\"${views.joinToString(" ") { escape(it) }}\"" + html.substring(at)
    }

    fun viewsOf(html: String): List<String> {
        val tag = firstTag(html) ?: return emptyList()
        val views = Regex("""\sdata-view="([^"]*)"""").find(tag.groupValues[2])?.groupValues?.get(1) ?: return emptyList()
        return views.split(' ').filter { it.isNotEmpty() }
    }

    // Comments are blanked rather than removed, so that the match's range still fits the original HTML.
    private fun firstTag(html: String): MatchResult? {
        val uncommented = html.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)) { " ".repeat(it.value.length) }
        return Regex("""<([a-zA-Z][\w-]*)([^>]*)>""").find(uncommented)
    }

    /**
     * Names come from devices, areas and services and may hold any text. Written into a module, one never becomes markup
     * or a placeholder, not even with a NUL between its braces, which the HTML parser drops from text.
     */
    fun escape(text: String) = markupFree(text).replace(BRACES, "{\u200B")

    private fun markupFree(text: String) = text.replace("\u0000", "\uFFFD").replace("&", "&amp;").replace("\"", "&quot;")
        .replace("<", "&lt;")

    /** A light whose color modes are not known yet is taken to dim; the page finds out. */
    fun EntityState.dims(): Boolean = colorModes().let { modes -> modes.isEmpty() || modes.any { it != "onoff" } }

    fun EntityState.deviceClass(): String? = attribute("device_class")

    fun EntityState.hasVolume(): Boolean = features() and VOLUME_SET != 0

    /** Whether a player can play in a group with others, by media_player.join. */
    fun EntityState.groups(): Boolean = features() and GROUPING != 0

    /** Whether a player can choose its source. */
    fun EntityState.choosesSource(): Boolean = features() and SELECT_SOURCE != 0

    private fun EntityState.features(): Int = (attributes["supported_features"] as? JsonPrimitive)?.intOrNull ?: 0

    private fun EntityState.colorModes(): List<String> =
        (attributes["supported_color_modes"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()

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

    /** The source of a tile's status line, an entity or entity:attribute, and the script's format for it. */
    private fun statusOf(entity: EntityState): Pair<String, String> {
        val id = entity.entityId
        return when (entity.domain) {
            "light", "fan", "cover", "vacuum", "weather", "timer" -> id to entity.domain
            "media_player" -> id to "media"
            "climate" -> id to "heating"
            "script" -> "$id:last_triggered" to "last"
            "calendar" -> id to "event"
            "todo" -> id to "todo"
            "sensor", "number", "input_number" -> id to formatOf(entity)
            "binary_sensor" -> id to if (entity.deviceClass() in OPENINGS) "opening" else "binary"
            "input_select", "select", "counter" -> id to "raw"
            else -> id to "state"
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

    private fun show(source: String, format: String) = "<span data-show=\"$source $format\"></span>"

    private fun html(
        tag: String,
        classes: List<String>,
        attributes: List<Pair<String, String?>>,
        fill: String?,
        icon: String,
        name: String,
        status: String,
        iconAttributes: String = "",
    ): String = buildString {
        append('<').append(tag).append(" class=\"").append(classes.joinToString(" ")).append('"')
        for ((key, value) in attributes) {
            append(' ').append(key)
            if (value != null) append("=\"").append(escape(value)).append('"')
        }
        append('>')
        if (fill != null) append("<span class=\"fill\" style=\"").append(fill).append("\"></span>")
        append("<svg class=\"icon\"").append(iconAttributes).append("><use href=\"#").append(icon).append("\"/></svg>")
        append("<span class=\"text\"><span class=\"name\">").append(escape(name)).append("</span>")
        append("<span class=\"status\">").append(status).append("</span></span></").append(tag).append('>')
    }

    private val BRACES = Regex("""\{(?=\{)""")
    private val SWITCHING = setOf("light", "switch", "input_boolean", "automation")
    val OPENINGS = setOf("door", "window", "opening", "garage_door")
    private const val VOLUME_SET = 4
    private const val SELECT_SOURCE = 2048
    private const val GROUPING = 524288
    private const val MOST_ITEMS = 8

    /** Tones for the dot of a scene until the script knows the colors it sets. */
    private val SCENE_TONES = listOf("#E3B866", "#C99A4E", "#D7A56B", "#B98A8F", "#8A7E8F", "#6B6478")
}
