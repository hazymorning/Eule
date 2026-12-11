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

        val open: String = string(R.string.example_open)
        val closed: String = string(R.string.example_closed)
        val detected: String = string(R.string.example_detected)
        val clear: String = string(R.string.example_clear)
        val idle: String = string(R.string.example_idle)
        val noEvents: String = string(R.string.example_no_events)
        val noChoices: String = string(R.string.example_no_choices)
        val start: String = string(R.string.example_start)
        val pause: String = string(R.string.example_pause)
        val dock: String = string(R.string.example_dock)
        val vacuum: Map<String, String> = mapOf(
            "cleaning" to string(R.string.example_vacuum_cleaning),
            "docked" to string(R.string.example_vacuum_docked),
            "returning" to string(R.string.example_vacuum_returning),
            "idle" to string(R.string.example_vacuum_idle),
            "paused" to string(R.string.example_vacuum_paused),
            "error" to string(R.string.example_vacuum_error),
            "unavailable" to unavailable,
        )
        val presence: Map<String, String> = mapOf(
            "home" to string(R.string.example_home_present),
            "not_home" to string(R.string.example_away),
        )
        val weather: Map<String, String> = mapOf(
            "clear-night" to string(R.string.example_weather_clear_night),
            "cloudy" to string(R.string.example_weather_cloudy),
            "exceptional" to string(R.string.example_weather_exceptional),
            "fog" to string(R.string.example_weather_fog),
            "hail" to string(R.string.example_weather_hail),
            "lightning" to string(R.string.example_weather_lightning),
            "lightning-rainy" to string(R.string.example_weather_lightning_rainy),
            "partlycloudy" to string(R.string.example_weather_partlycloudy),
            "pouring" to string(R.string.example_weather_pouring),
            "rainy" to string(R.string.example_weather_rainy),
            "snowy" to string(R.string.example_weather_snowy),
            "snowy-rainy" to string(R.string.example_weather_snowy_rainy),
            "sunny" to string(R.string.example_weather_sunny),
            "windy" to string(R.string.example_weather_windy),
            "windy-variant" to string(R.string.example_weather_windy),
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

    /** One of the page's views, as a chip at the top; the first view is the page's start. */
    class View(val name: String, val title: String, val icon: String, val kind: String = "", val status: String = "")

    /** The chips that choose a view; each module names its views with [inViews]. */
    fun views(label: String, views: List<View>): String {
        val chips = views.mapIndexed { index, view ->
            val href = if (index == 0) "#" else "#${escape(view.name)}"
            val kind = if (view.kind.isEmpty()) "" else " ${view.kind}"
            "  <a class=\"chip$kind\" href=\"$href\" data-view-link=\"${escape(view.name)}\">\n" +
                "    <i class=\"icon icon-${view.icon}\"></i>\n" +
                "    <span class=\"text\"><span class=\"name\">${escape(view.title)}</span>${view.status}</span>\n  </a>"
        }
        return "<nav class=\"chips\" aria-label=\"${escape(label)}\">\n${chips.joinToString("\n")}\n</nav>"
    }

    /** The module shows in these views only: the first element of its HTML names them. */
    fun inViews(html: String, views: List<String>): String {
        val tag = Regex("""<([a-zA-Z][\w-]*)""").find(html.replace(Regex("""<!--.*?-->""", RegexOption.DOT_MATCHES_ALL)) { " ".repeat(it.value.length) })
            ?: return html
        val at = tag.range.last + 1
        return html.substring(0, at) + " data-view=\"${views.joinToString(" ") { escape(it) }}\"" + html.substring(at)
    }

    /** A count of what is on, such as "3 on", for a chip or a heading. */
    fun countOn(ids: List<String>, texts: Texts) =
        "<span class=\"status\" data-count=\"${ids.joinToString(" ")}\" data-count-text=\"${escape(texts.countOn)}\" " +
            "data-count-none=\"${escape(texts.noneOn)}\"></span>"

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
        val modes = entity.colorModes()
        val swatches = buildString {
            if (modes.isEmpty() || modes.contains("color_temp")) {
                append("\n  <div class=\"swatches\" data-needs=\"color_temp\" data-for=\"$id\">")
                for ((name, kelvin) in texts.whites) {
                    append("\n    ").append(swatch(id, name, WHITE_SWATCHES.getValue(kelvin), "\"color_temp_kelvin\": $kelvin"))
                }
                append("\n  </div>")
            }
            if (modes.isEmpty() || modes.any { it in COLOR_MODES }) {
                append("\n  <div class=\"swatches\" data-needs=\"color\" data-for=\"$id\">")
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
    fun toggle(entity: EntityState, texts: Texts, icon: String? = null): String {
        val id = entity.entityId
        val shown = icon ?: when (entity.domain) {
            "light", "group" -> "lightbulb"
            "fan" -> "fan"
            "switch" -> "power"
            else -> "toggle"
        }
        // A group has no toggle of its own; Home Assistant's switches any entity.
        val action = if (entity.domain == "group") "homeassistant.toggle" else "${entity.domain}.toggle"
        return """
            |<button class="tile toggle" data-entity="$id" data-action="$action" aria-label="{{ $id.friendly_name }}">
            |  <i class="icon icon-$shown"></i>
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
        // Words for every mode a thermostat may have, where its own are not known yet.
        val names = modesJson(texts, modes.ifEmpty { texts.modes.keys.toList() })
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
            |  ${dial(id, texts)}${if (buttons.isEmpty()) "\n  <div class=\"modes\" data-modes-of=\"$id\" data-labels='${modesJson(texts, texts.modes.keys.toList())}'></div>" else "\n  <div class=\"modes\">$buttons\n  </div>"}
            |</div>
        """.trimMargin()
    }

    /**
     * What a sensor reads, in the numbers of the page's language, or a time or a text as it comes; a binary sensor
     * says what it means, such as open or closed, and an open window or door asks for a look.
     */
    fun reading(entity: EntityState, texts: Texts, icon: String? = null): String {
        val id = entity.entityId
        val kind = entity.deviceClass()
        val opening = kind in OPENINGS
        val status = when {
            entity.domain == "binary_sensor" || entity.domain == "schedule" -> {
                val (on, off) = when {
                    opening -> texts.open to texts.closed
                    kind in PRESENCE -> texts.detected to texts.clear
                    else -> texts.on to texts.off
                }
                "<span class=\"status\" data-on=\"${escape(on)}\" data-off=\"${escape(off)}\" data-unavailable=\"${escape(texts.unavailable)}\"></span>"
            }
            else -> "<span class=\"status\" data-reading=\"$id\">${readingText(entity)}</span>"
        }
        return """
            |<div class="tile reading${if (opening) " alert" else ""}" data-entity="$id">
            |  <i class="icon icon-${icon ?: readingIcon(entity)}"></i>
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
        "door", "garage_door" -> "door"
        "window", "opening" -> "window"
        "motion", "occupancy", "presence" -> "motion"
        else -> if (entity.domain == "input_datetime") "schedule" else "sensor"
    }

    /**
     * A device with more states than on and off, such as a television: a tap switches it, and it is on while it is not
     * off.
     */
    fun device(entity: EntityState, texts: Texts, icon: String): String {
        val id = entity.entityId
        return """
            |<button class="tile device toggle" data-entity="$id" data-action="${entity.domain}.toggle" aria-label="{{ $id.friendly_name }}">
            |  <i class="icon icon-$icon"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    ${status(texts)}
            |  </span>
            |</button>
        """.trimMargin()
    }

    /** A timer that counts down while it runs. */
    fun timer(entity: EntityState, texts: Texts, icon: String = "timer"): String {
        val id = entity.entityId
        return """
            |<div class="tile reading" data-entity="$id">
            |  <i class="icon icon-$icon"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    <span class="status" data-timer="$id" data-idle="${escape(texts.idle)}"></span>
            |  </span>
            |</div>
        """.trimMargin()
    }

    /** The next event of a calendar, and when it starts. */
    fun calendar(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        return """
            |<div class="tile reading" data-entity="$id">
            |  <i class="icon icon-calendar"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.message }}</span>
            |    <span class="status" data-time="$id start_time" data-none="${escape(texts.noEvents)}"></span>
            |  </span>
            |</div>
        """.trimMargin()
    }

    /**
     * A vacuum: its state on a tile, and a sheet to start, pause and send it home, with what it reports and its map.
     * [readings] are the vacuum's own sensors, such as its battery; [map] an image entity of its map.
     */
    fun vacuum(entity: EntityState, texts: Texts, readings: List<EntityState> = emptyList(), map: String? = null): String {
        val id = entity.entityId
        val sheet = sheetId(id)
        val words = labelsJson(texts.vacuum)
        val action = { service: String, icon: String, word: String ->
            "<button data-entity=\"$id\" data-action=\"vacuum.$service\"><i class=\"icon icon-$icon\"></i><span>${escape(word)}</span></button>"
        }
        val rows = readings.joinToString("") { reading ->
            "\n    <li data-entity=\"${reading.entityId}\"><i class=\"icon icon-${readingIcon(reading)}\"></i>" +
                "<span>{{ ${reading.entityId}.friendly_name }}</span><strong data-reading=\"${reading.entityId}\">${readingText(reading)}</strong></li>"
        }
        val list = if (rows.isEmpty()) "" else "\n  <ul class=\"readings\">$rows\n  </ul>"
        val picture = map?.let { "\n  <img class=\"map\" src=\"{{ $it.entity_picture }}\" alt=\"\" data-camera=\"$it\">" }.orEmpty()
        return """
            |<button class="tile device vacuum" data-entity="$id" popovertarget="$sheet">
            |  <i class="icon icon-vacuum"></i>
            |  <span class="text">
            |    <span class="name">{{ $id.friendly_name }}</span>
            |    <span class="status" data-label="$id" data-labels='$words'></span>
            |  </span>
            |</button>
            |<div class="sheet" id="$sheet" popover>
            |  <header class="sheet-header">
            |    <span class="text">
            |      <h2>{{ $id.friendly_name }}</h2>
            |      <span class="status" data-label="$id" data-labels='$words'></span>
            |    </span>
            |    ${close(sheet, texts)}
            |  </header>
            |  <div class="actions">
            |    ${action("start", "play", texts.start)}
            |    ${action("pause", "pause", texts.pause)}
            |    ${action("return_to_base", "home", texts.dock)}
            |  </div>$list$picture
            |</div>
        """.trimMargin()
    }

    /** The weather now, and the next days as Home Assistant forecasts them. */
    fun weather(entity: EntityState, texts: Texts): String {
        val id = entity.entityId
        return """
            |<article class="card weather" data-entity="$id">
            |  <div class="now">
            |    <i class="icon icon-weather"></i>
            |    <span class="text">
            |      <span class="degrees">{{ $id.temperature }}°</span>
            |      <span class="status" data-label="$id" data-labels='${labelsJson(texts.weather)}'></span>
            |    </span>
            |  </div>
            |  <ol class="forecast" data-forecast="$id"></ol>
            |</article>
        """.trimMargin()
    }

    /** A helper with a few choices, such as a phase: one button each, made from what Home Assistant offers. */
    fun choice(entity: EntityState, texts: Texts, icon: String = "tune"): String {
        val id = entity.entityId
        return """
            |<div class="card choice" data-entity="$id">
            |  <span class="choice-title"><i class="icon icon-$icon"></i><span class="name">{{ $id.friendly_name }}</span></span>
            |  <div class="options" data-options="$id" data-none="${escape(texts.noChoices)}"></div>
            |</div>
        """.trimMargin()
    }

    /** A player's sources, such as a television's apps or an amplifier's inputs, one button each. */
    fun sources(entity: EntityState, texts: Texts, icon: String = "apps"): String {
        val id = entity.entityId
        return """
            |<div class="card choice" data-entity="$id">
            |  <span class="choice-title"><i class="icon icon-$icon"></i><span class="name">{{ $id.friendly_name }}</span></span>
            |  <div class="options" data-options="$id" data-list="source_list" data-choose="media_player.select_source" data-key="source" data-current="source" data-none="${escape(texts.noChoices)}"></div>
            |</div>
        """.trimMargin()
    }

    /** The people of the home, each saying whether they are there. */
    fun people(entities: List<EntityState>, texts: Texts): String {
        val words = labelsJson(texts.presence)
        val pills = entities.joinToString("\n") { person ->
            val id = person.entityId
            "  <span class=\"person\" data-entity=\"$id\"><i class=\"icon icon-person\"></i>{{ $id.friendly_name }}" +
                "<span class=\"status\" data-label=\"$id\" data-labels='$words'></span></span>"
        }
        return "<div class=\"people\">\n$pills\n</div>"
    }

    private fun sheetId(id: String) = "sheet-" + id.replace('.', '-').replace('_', '-')

    /** Words for states as JSON, for an attribute in single quotes. */
    private fun labelsJson(words: Map<String, String>): String {
        val json = "{" + words.entries.joinToString(", ") { (state, word) -> "\"${escapeJson(state)}\": \"${escapeJson(word)}\"" } + "}"
        return json.replace("&", "&amp;").replace("'", "&#39;")
    }

    fun escape(text: String) = text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private fun escapeJson(text: String) = text.replace("\\", "\\\\").replace("\"", "\\\"")

    /** Whether a light dims; one whose modes are not known yet is taken to, and the page finds out. */
    fun EntityState.dims(): Boolean = colorModes().let { modes -> modes.isEmpty() || modes.any { it != "onoff" } }

    fun EntityState.colorModes(): List<String> =
        (attributes["supported_color_modes"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()

    fun EntityState.deviceClass(): String? = (attributes["device_class"] as? JsonPrimitive)?.contentOrNull

    private val COLOR_MODES = setOf("hs", "rgb", "rgbw", "rgbww", "xy")
    private val OPENINGS = setOf("door", "window", "opening", "garage_door")
    private val PRESENCE = setOf("motion", "occupancy", "presence")
}
