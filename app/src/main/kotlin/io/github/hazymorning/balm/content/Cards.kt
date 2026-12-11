package io.github.hazymorning.balm.content

import android.content.Context
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.ha.EntityState
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The cards of the Home style, each the content of one module: what the examples are made of, and what the card
 * picker adds. Names and values come as placeholders, so a card shows what Home Assistant says now.
 */
object Cards {
    /** The words on the cards, in the app's language when they are made. */
    class Texts(val string: (Int) -> String, private val plural: (Int, Int) -> String) {
        constructor(context: Context) : this(context::getString, { id, count -> context.resources.getQuantityString(id, count, count) })

        val on: String = string(R.string.example_on)
        val off: String = string(R.string.example_off)
        val unavailable: String = string(R.string.example_unavailable)
        val brightness: String = string(R.string.example_brightness)
        val close: String = string(R.string.example_popup_close)
        val scene: String = string(R.string.example_scene)
        val script: String = string(R.string.example_script_kind)
        val nothingPlaying: String = string(R.string.example_nothing_playing)
        val playPause: String = string(R.string.example_play_pause)
        val previous: String = string(R.string.example_previous)
        val next: String = string(R.string.example_next)
        val volume: String = string(R.string.example_volume)
        val lower: String = string(R.string.example_lower)
        val raise: String = string(R.string.example_raise)
        val countOn: String = string(R.string.example_count_on)
        val noneOn: String = string(R.string.example_none_on)
        val turnAllOff: String = string(R.string.example_turn_all_off)
        val readings: String = string(R.string.example_readings)
        val whites: List<Pair<String, String>> = listOf(
            string(R.string.example_warm_white) to "2700",
            string(R.string.example_neutral_white) to "4000",
            string(R.string.example_cool_white) to "6500",
        )
        val colors: List<Pair<String, String>> = listOf(
            string(R.string.example_color_red) to "255, 92, 77",
            string(R.string.example_color_orange) to "255, 167, 38",
            string(R.string.example_color_green) to "102, 187, 106",
            string(R.string.example_color_blue) to "66, 133, 244",
            string(R.string.example_color_purple) to "171, 71, 188",
        )
        val modes: Map<String, String> = mapOf(
            "off" to off,
            "heat" to string(R.string.example_mode_heat),
            "cool" to string(R.string.example_mode_cool),
            "heat_cool" to string(R.string.example_mode_heat_cool),
            "auto" to string(R.string.example_mode_auto),
            "dry" to string(R.string.example_mode_dry),
            "fan_only" to string(R.string.example_mode_fan),
        )

        fun cameras(count: Int): String = plural(R.plurals.example_camera_count, count)
    }

    /** The CSS color of each white a light can take, warm to cool. */
    private val WHITE_SWATCHES = mapOf("2700" to "#ffcf9e", "4000" to "#fff1de", "6500" to "#e3edff")

    fun header(title: String) = """
        <header class="home-header">
          <h1>${escape(title)}</h1>
          <p data-today></p>
        </header>
    """.trimIndent()

    fun sectionTitle(id: String, title: String) = "<h2 class=\"section-title\" id=\"${escape(id)}\">${escape(title)}</h2>"

    /** A light that dims: tap to switch, drag across to dim, and hold for its sheet. Others become a plain tile. */
    fun light(entity: EntityState, texts: Texts, withSheet: Boolean = true): String {
        if (!entity.dims()) return toggle(entity, texts)
        val id = entity.entityId
        val sheet = sheetId(id)
        val tile = """
            |<div class="tile light" data-entity="$id" data-drag="x"${if (withSheet) " data-sheet=\"$sheet\"" else ""}>
            |  <span class="fill" style="--level: {{ $id.brightness }}; --max: 255"></span>
            |  <button class="toggle" data-entity="$id" data-action="light.toggle" aria-label="{{ $id.friendly_name }}">
            |    <i class="icon icon-lightbulb"></i>
            |    <span class="text">
            |      <span class="name">{{ $id.friendly_name }}</span>
            |      ${status(texts, brightness = id)}
            |    </span>
            |  </button>
            |  ${level(id, texts)}
            |</div>
        """.trimMargin()
        if (!withSheet) return tile
        val swatches = buildString {
            if (entity.colorModes().contains("color_temp")) {
                append("\n  <div class=\"swatches\">")
                for ((name, kelvin) in texts.whites) {
                    append("\n    ").append(swatch(id, name, WHITE_SWATCHES.getValue(kelvin), "\"color_temp_kelvin\": $kelvin"))
                }
                append("\n  </div>")
            }
            if (entity.colorModes().any { it in COLOR_MODES }) {
                append("\n  <div class=\"swatches\">")
                for ((name, rgb) in texts.colors) {
                    append("\n    ").append(swatch(id, name, "rgb($rgb)", "\"rgb_color\": [$rgb]"))
                }
                append("\n  </div>")
            }
        }
        return """
            |$tile
            |<div class="sheet" id="$sheet" popover>
            |  <header class="sheet-header" data-entity="$id">
            |    <span class="text">
            |      <h2>{{ $id.friendly_name }}</h2>
            |      ${status(texts, brightness = id)}
            |    </span>
            |    ${close(sheet, texts)}
            |  </header>
            |  <div class="pill" data-entity="$id" data-drag="y">
            |    <span class="fill" style="--level: {{ $id.brightness }}; --max: 255"></span>
            |    <button class="toggle" data-entity="$id" data-action="light.toggle" aria-label="{{ $id.friendly_name }}">
            |      <i class="icon icon-lightbulb"></i>
            |      <span class="status" data-brightness="$id" data-on="${escape(texts.on)}" data-off="${escape(texts.off)}"></span>
            |    </button>
            |    ${level(id, texts)}
            |  </div>$swatches
            |</div>
        """.trimMargin()
    }

    /** A device that switches on and off with a tap. */
    fun toggle(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        val icon = when (entity.domain) {
            "light" -> "lightbulb"
            "fan" -> "fan"
            "switch" -> "power"
            else -> "toggle"
        }
        return """
            |<button class="tile toggle" data-entity="$id" data-action="${entity.domain}.toggle" aria-label="{{ $id.friendly_name }}">
            |  <i class="icon icon-$icon"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    ${status(texts)}
            |  </span>
            |</button>
        """.trimMargin()
    }

    /** A thermostat: its mode and the room's temperature, and a sheet to set its target and mode. */
    fun climate(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        val sheet = sheetId(id)
        val modes = (entity.attributes["hvac_modes"] as? JsonArray).orEmpty().mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        val names = modesJson(texts, modes)
        val buttons = modes.joinToString("") { mode ->
            "\n    <button class=\"mode\" data-entity=\"$id\" data-action=\"climate.set_hvac_mode\" " +
                "data-params='{\"hvac_mode\": \"${escapeJson(mode)}\"}' data-mode=\"${escape(mode)}\">" +
                "${escape(texts.modes[mode] ?: mode)}</button>"
        }
        return """
            |<button class="tile climate" data-entity="$id" popovertarget="$sheet">
            |  <i class="icon icon-thermostat"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    <span class="status" data-climate="$id" data-modes='$names'></span>
            |  </span>
            |</button>
            |<div class="sheet" id="$sheet" popover>
            |  <header class="sheet-header">
            |    <span class="text">
            |      <h2>{{ $id.friendly_name }}</h2>
            |      <span class="status" data-climate="$id" data-modes='$names'></span>
            |    </span>
            |    ${close(sheet, texts)}
            |  </header>
            |  ${dial(id, texts)}${if (buttons.isEmpty()) "" else "\n  <div class=\"modes\">$buttons\n  </div>"}
            |</div>
        """.trimMargin()
    }

    /** What a sensor reads, in the numbers of the page's language; a binary sensor says on or off. */
    fun reading(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        val status = if (entity.domain == "binary_sensor") {
            status(texts)
        } else {
            "<span class=\"status\" data-reading=\"$id\">${readingText(entity)}</span>"
        }
        return """
            |<div class="tile reading" data-entity="$id">
            |  <i class="icon icon-${readingIcon(entity)}"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    $status
            |  </span>
            |</div>
        """.trimMargin()
    }

    /** A scene or a script, started with a tap. */
    fun starter(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        val scene = entity.domain == "scene"
        return """
            |<button class="tile scene" data-entity="$id" data-action="${entity.domain}.turn_on">
            |  <i class="icon icon-${if (scene) "palette" else "script"}"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    <span class="status">${escape(if (scene) texts.scene else texts.script)}</span>
            |  </span>
            |</button>
        """.trimMargin()
    }

    fun media(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        return """
            |<article class="card media" data-entity="$id">
            |  <div class="now">
            |    <span class="art"><i class="icon icon-music"></i><img src="{{ $id.entity_picture }}" alt=""></span>
            |    <span class="text">
            |      <span class="name">{{ $id.media_title }}</span>
            |      <span class="status">{{ $id.media_artist }}</span>
            |      <span class="name idle">${escape(texts.nothingPlaying)}</span>
            |      <span class="status idle">{{ $id.friendly_name }}</span>
            |    </span>
            |    <button class="play" data-entity="$id" data-action="media_player.media_play_pause" aria-label="${escape(texts.playPause)}">
            |      <i class="icon icon-play"></i><i class="icon icon-pause"></i>
            |    </button>
            |  </div>
            |  <div class="timeline">
            |    <button class="skip" data-entity="$id" data-action="media_player.media_previous_track"
            |            aria-label="${escape(texts.previous)}"><i class="icon icon-previous"></i></button>
            |    <span class="track"><span class="progress" data-progress="$id"></span></span>
            |    <button class="skip" data-entity="$id" data-action="media_player.media_next_track"
            |            aria-label="${escape(texts.next)}"><i class="icon icon-next"></i></button>
            |  </div>
            |  <label class="volume">
            |    <i class="icon icon-volume"></i>
            |    <input type="range" min="0" max="1" step="0.01" value="{{ $id.volume_level }}"
            |           data-entity="$id" data-action="media_player.volume_set" data-params='{"volume_level": ${'$'}value}'
            |           aria-label="${escape(texts.volume)}">
            |  </label>
            |</article>
        """.trimMargin()
    }

    fun camera(entity: EntityState): String {
        val id = entity.entityId
        return """
            |<figure class="card camera" data-entity="$id">
            |  <img src="{{ $id.entity_picture }}" alt="" data-camera="$id">
            |  <figcaption><i class="icon icon-camera"></i><span>{{ $id.friendly_name }}</span></figcaption>
            |</figure>
        """.trimMargin()
    }

    /** The row of areas under the title, each opening its sheet: all lights, the climate, the cameras. */
    fun areas(
        label: String,
        lighting: Pair<String, List<EntityState>>?,
        climate: Triple<String, List<EntityState>, List<EntityState>>?,
        cameras: Pair<String, List<EntityState>>?,
        texts: Texts,
    ): String = buildString {
        append("<nav class=\"chips\" aria-label=\"").append(escape(label)).append("\">")
        val sheets = StringBuilder()
        if (lighting != null) {
            val (title, lights) = lighting
            val ids = lights.joinToString(" ") { it.entityId }
            val count = "data-count=\"$ids\" data-count-text=\"${escape(texts.countOn)}\" data-count-none=\"${escape(texts.noneOn)}\""
            append(chip("lighting", "lightbulb", title, "<span class=\"status\" $count></span>", "sheet-lighting"))
            val all = lights.joinToString(", ") { "\"${it.entityId}\"" }
            sheets.append("\n<div class=\"sheet\" id=\"sheet-lighting\" popover>\n")
                .append(sheetHeader(title, "<span class=\"status\" $count></span>", "sheet-lighting", texts))
                .append("\n  <div class=\"grid\">\n")
                .append(lights.joinToString("\n") { indent(light(it, texts, withSheet = false), 4) })
                .append("\n  </div>\n")
                .append("  <button class=\"action\" data-action=\"light.turn_off\" data-params='{\"entity_id\": [$all]}'>")
                .append(escape(texts.turnAllOff)).append("</button>\n</div>")
        }
        if (climate != null) {
            val (title, thermostats, readings) = climate
            val status = readings.firstOrNull { it.deviceClass() == "temperature" }?.let { first ->
                "<span class=\"status\" data-reading=\"${first.entityId}\">${readingText(first)}</span>"
            } ?: thermostats.firstOrNull()?.let { "<span class=\"status\" data-climate=\"${it.entityId}\" data-modes='{}'></span>" }
                ?: "<span class=\"status\"></span>"
            append(chip("climate", "thermostat", title, status, "sheet-climate"))
            sheets.append("\n<div class=\"sheet\" id=\"sheet-climate\" popover>\n")
                .append(sheetHeader(title, "", "sheet-climate", texts))
            for (thermostat in thermostats) {
                sheets.append("\n  <h3>{{ ${thermostat.entityId}.friendly_name }}</h3>\n  ").append(dial(thermostat.entityId, texts))
            }
            if (readings.isNotEmpty()) {
                if (thermostats.isNotEmpty()) sheets.append("\n  <h3>").append(escape(texts.readings)).append("</h3>")
                sheets.append("\n  <ul class=\"readings\">")
                for (reading in readings) {
                    val id = reading.entityId
                    sheets.append("\n    <li data-entity=\"$id\"><i class=\"icon icon-${readingIcon(reading)}\"></i>")
                        .append("<span>{{ $id.friendly_name }}</span><strong data-reading=\"$id\">${readingText(reading)}</strong></li>")
                }
                sheets.append("\n  </ul>")
            }
            sheets.append("\n</div>")
        }
        if (cameras != null) {
            val (title, list) = cameras
            val count = "<span class=\"status\">${escape(texts.cameras(list.size))}</span>"
            append(chip("cameras", "camera", title, count, "sheet-cameras"))
            sheets.append("\n<div class=\"sheet\" id=\"sheet-cameras\" popover>\n")
                .append(sheetHeader(title, count, "sheet-cameras", texts)).append("\n")
                .append(list.joinToString("\n") { indent(camera(it), 2) })
                .append("\n</div>")
        }
        append("\n</nav>").append(sheets)
    }

    class MenuItem(val target: String, val icon: String, val title: String)

    fun menu(items: List<MenuItem>, label: String): String {
        val links = items.joinToString("\n") { item ->
            "  <a href=\"#${item.target}\"><span class=\"indicator\"><i class=\"icon icon-${item.icon}\"></i></span>" +
                "<span>${escape(item.title)}</span></a>"
        }
        return "<nav class=\"dock\" aria-label=\"${escape(label)}\">\n$links\n</nav>"
    }

    private fun chip(kind: String, icon: String, title: String, status: String, sheet: String) =
        "\n  <button class=\"chip $kind\" popovertarget=\"$sheet\">\n    <i class=\"icon icon-$icon\"></i>\n" +
            "    <span class=\"text\"><span class=\"name\">${escape(title)}</span>$status</span>\n  </button>"

    private fun sheetHeader(title: String, status: String, sheet: String, texts: Texts) =
        "  <header class=\"sheet-header\">\n    <span class=\"text\"><h2>${escape(title)}</h2>$status</span>\n" +
            "    ${close(sheet, texts)}\n  </header>"

    private fun close(sheet: String, texts: Texts) =
        "<button class=\"close\" popovertarget=\"$sheet\" popovertargetaction=\"hide\" aria-label=\"${escape(texts.close)}\">" +
            "<i class=\"icon icon-close\"></i></button>"

    private fun dial(id: String, texts: Texts) =
        "<div class=\"dial\" data-dial=\"$id\">\n" +
            "    <button class=\"step\" data-step=\"-1\" aria-label=\"${escape(texts.lower)}\"><i class=\"icon icon-remove\"></i></button>\n" +
            "    <span class=\"target\" data-target aria-live=\"polite\">{{ $id.temperature }}</span>\n" +
            "    <button class=\"step\" data-step=\"1\" aria-label=\"${escape(texts.raise)}\"><i class=\"icon icon-add\"></i></button>\n" +
            "  </div>"

    private fun status(texts: Texts, brightness: String? = null): String {
        val follow = if (brightness != null) " data-brightness=\"$brightness\"" else ""
        return "<span class=\"status\"$follow data-on=\"${escape(texts.on)}\" data-off=\"${escape(texts.off)}\" " +
            "data-unavailable=\"${escape(texts.unavailable)}\"></span>"
    }

    private fun level(id: String, texts: Texts) =
        "<input class=\"level\" type=\"range\" min=\"0\" max=\"255\" step=\"1\" value=\"{{ $id.brightness }}\" " +
            "data-entity=\"$id\" data-action=\"light.turn_on\" data-params='{\"brightness\": ${'$'}value}' " +
            "aria-label=\"{{ $id.friendly_name }} · ${escape(texts.brightness)}\">"

    private fun swatch(id: String, name: String, color: String, params: String) =
        "<button class=\"swatch\" style=\"--swatch: $color\" data-entity=\"$id\" data-action=\"light.turn_on\" " +
            "data-params='{$params}' aria-label=\"${escape(name)}\"></button>"

    /** The names of a thermostat's modes as JSON, for an attribute in single quotes. */
    private fun modesJson(texts: Texts, modes: List<String>): String {
        val json = "{" + modes.joinToString(", ") { "\"${escapeJson(it)}\": \"${escapeJson(texts.modes[it] ?: it)}\"" } + "}"
        return json.replace("&", "&amp;").replace("'", "&#39;")
    }

    private fun readingText(entity: EntityState): String {
        val id = entity.entityId
        return if (entity.attributes.containsKey("unit_of_measurement")) "{{ $id }} {{ $id.unit_of_measurement }}" else "{{ $id }}"
    }

    private fun readingIcon(entity: EntityState) = when (entity.deviceClass()) {
        "temperature" -> "temperature"
        "humidity" -> "humidity"
        else -> "sensor"
    }

    private fun sheetId(id: String) = "sheet-" + id.replace('.', '-').replace('_', '-')

    private fun indent(text: String, spaces: Int) = text.lines().joinToString("\n") { " ".repeat(spaces) + it }

    fun escape(text: String) = text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private fun escapeJson(text: String) = text.replace("\\", "\\\\").replace("\"", "\\\"")

    fun EntityState.dims(): Boolean = colorModes().any { it != "onoff" }

    fun EntityState.colorModes(): List<String> =
        (attributes["supported_color_modes"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()

    fun EntityState.deviceClass(): String? = (attributes["device_class"] as? JsonPrimitive)?.contentOrNull

    private val COLOR_MODES = setOf("hs", "rgb", "rgbw", "rgbww", "xy")
}
