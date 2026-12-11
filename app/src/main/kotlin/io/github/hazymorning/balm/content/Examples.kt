package io.github.hazymorning.balm.content

import android.content.Context
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.Catalog
import io.github.hazymorning.balm.ha.EntityState
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

/**
 * The first dashboard: a small design system in the manner of a smart home app (tiles, level cards, a media card,
 * section headers and a menu bar), a script that brings its details to life, and modules made from the user's own
 * entities. Everything comes as ordinary blocks, to keep, change or copy from.
 */
object Examples {
    private val toggleDomains = listOf("switch", "input_boolean", "fan", "light")

    fun create(context: Context, catalog: Catalog, home: String?): List<Block> {
        val text = context.resources
        val usable = catalog.entities.filter { it.state != "unavailable" && it.state != "unknown" }.ifEmpty { catalog.entities }
        val hint = text.getString(R.string.example_stand_in)
        val on = text.getString(R.string.example_on)
        val off = text.getString(R.string.example_off)
        val sections = mutableListOf<Section>()
        val modules = mutableListOf<Block>()

        modules += module(text.getString(R.string.example_title), pageHeader(home?.takeIf { it.isNotBlank() } ?: text.getString(R.string.example_home)))

        // Lights that dim get level cards; the first slider of the set, even without such a light.
        val lights = usable.filter { it.domain == "light" && it.dims() }.take(MAX_LIGHTS)
        val levels = if (lights.isNotEmpty()) {
            lights.map { light -> Level.light(light, text.getString(R.string.example_brightness)) }
        } else {
            listOf(sliderFor(usable) ?: sliderFor(catalog.entities) ?: Level.standIn(text.getString(R.string.example_value)))
        }
        val lightsSection = Section("lights", text.getString(R.string.example_lights), "bulb")
        sections += lightsSection
        modules += module(lightsSection.title, sectionHeader(lightsSection, levels.filter { it.light }.map { it.entity }, text.getString(R.string.example_count_on)))
        levels.forEach { level ->
            val content = levelCard(level, on, off)
            modules += module(level.name, if (level.standIn) "<!-- $hint -->\n$content" else content)
        }

        // Devices that switch: tiles, and a tile that opens a sheet with readings.
        val shown = levels.map { it.entity }.toSet()
        val toggles = toggleDomains.flatMap { domain ->
            usable.filter { it.domain == domain && it.entityId !in shown && (it.state == "on" || it.state == "off") }
        }.take(MAX_TOGGLES)
        val devices = Section("devices", text.getString(R.string.example_devices), "toggle")
        sections += devices
        modules += module(devices.title, sectionHeader(devices, toggles.map { it.entityId }, text.getString(R.string.example_count_on)))
        if (toggles.isEmpty()) {
            modules += module(text.getString(R.string.example_stand_in_name), "<!-- $hint -->\n" + toggleTile(STAND_IN_TOGGLE, "input_boolean", on, off))
        } else {
            toggles.forEach { modules += module(it.friendlyName, toggleTile(it.entityId, it.domain, on, off)) }
        }
        val readings = (usable.filter { it.domain == "sensor" && it.isNumber() } + usable.filter { it.domain == "binary_sensor" })
            .distinctBy { it.entityId }
            .take(MAX_READINGS)
            .map { it.entityId to it.attributes.containsKey("unit_of_measurement") }
            .ifEmpty { listOf(STAND_IN_SENSOR to false) }
        val sheet = sensorTile(text.getString(R.string.example_sensors), text.getString(R.string.example_popup_close), readings)
        modules += module(text.getString(R.string.example_sensors), if (readings.first().first == STAND_IN_SENSOR) "<!-- $hint -->\n$sheet" else sheet)

        // Media: the player that plays, or else the first that is on, or else any.
        val players = usable.filter { it.domain == "media_player" }
        val player = players.firstOrNull { it.state == "playing" } ?: players.firstOrNull { it.state != "off" } ?: players.firstOrNull()
        if (player != null) {
            val media = Section("media", text.getString(R.string.example_media), "music")
            sections += media
            modules += module(media.title, sectionHeader(media, emptyList(), ""))
            modules += module(player.friendlyName, mediaCard(player, context))
        }

        // Scenes and scripts: tiles that start them.
        val starters = (usable.filter { it.domain == "scene" } + usable.filter { it.domain == "script" }).take(MAX_SCENES)
        if (starters.isNotEmpty()) {
            val scenes = Section("scenes", text.getString(R.string.example_scenes), "scene")
            sections += scenes
            modules += module(scenes.title, sectionHeader(scenes, emptyList(), ""))
            starters.forEach { starter ->
                val kind = text.getString(if (starter.domain == "scene") R.string.example_scene else R.string.example_script_kind)
                modules += module(starter.friendlyName, sceneTile(starter.entityId, starter.domain, kind))
            }
        }

        modules += module(text.getString(R.string.example_menu), menu(sections, text.getString(R.string.example_menu)))

        return listOf(
            Block(kind = BlockKind.STYLE, name = text.getString(R.string.example_style), content = STYLESHEET),
            Block(kind = BlockKind.SCRIPT, name = text.getString(R.string.example_script), content = SCRIPT),
        ) + modules
    }

    private class Section(val id: String, val title: String, val icon: String)

    /** A card that sets one value by dragging across it, from a light's brightness to a player's volume. */
    private class Level(
        val entity: String,
        val name: String,
        val domain: String,
        val action: String,
        val parameter: String,
        val value: String,
        val min: String,
        val max: String,
        val step: String,
        val label: String,
        val shown: String,
        val icon: String,
        val light: Boolean = false,
        val power: Boolean = false,
        val standIn: Boolean = false,
    ) {
        companion object {
            fun light(it: EntityState, label: String): Level {
                val id = it.entityId
                return Level(
                    id, it.friendlyName, "light", "light.turn_on", "brightness", "{{ $id.brightness }}", "1", "255", "1",
                    label, "", "bulb", light = true, power = true,
                )
            }

            fun standIn(label: String): Level {
                val id = STAND_IN_LEVEL
                return Level(
                    id, "{{ $id.friendly_name }}", "input_number", "input_number.set_value", "value", "{{ $id }}",
                    "{{ $id.min }}", "{{ $id.max }}", "{{ $id.step }}", label, "{{ $id }}", "tune", standIn = true,
                )
            }
        }
    }

    /** The first entity that a level card can set, by what it supports rather than by what it shows right now. */
    private fun sliderFor(entities: List<EntityState>): Level? {
        entities.firstOrNull { it.domain == "input_number" || it.domain == "number" }?.let {
            val id = it.entityId
            return Level(
                id, it.friendlyName, it.domain, "${it.domain}.set_value", "value", "{{ $id }}", "{{ $id.min }}", "{{ $id.max }}",
                "{{ $id.step }}", it.friendlyName, "{{ $id }} {{ $id.unit_of_measurement }}", "tune",
            )
        }
        entities.firstOrNull { it.domain == "media_player" && it.supports(MEDIA_VOLUME_SET) }?.let {
            val id = it.entityId
            return Level(
                id, it.friendlyName, "media_player", "media_player.volume_set", "volume_level", "{{ $id.volume_level }}", "0", "1",
                "0.01", it.friendlyName, "", "volume",
            )
        }
        entities.firstOrNull { it.domain == "cover" && it.supports(COVER_SET_POSITION) }?.let {
            val id = it.entityId
            return Level(
                id, it.friendlyName, "cover", "cover.set_cover_position", "position", "{{ $id.current_position }}", "0", "100", "1",
                it.friendlyName, "{{ $id.current_position }} %", "tune",
            )
        }
        entities.firstOrNull { it.domain == "fan" && it.supports(FAN_SET_SPEED) }?.let {
            val id = it.entityId
            return Level(
                id, it.friendlyName, "fan", "fan.set_percentage", "percentage", "{{ $id.percentage }}", "0", "100", "1",
                it.friendlyName, "{{ $id.percentage }} %", "fan", power = true,
            )
        }
        return null
    }

    private fun module(name: String, content: String) = Block(kind = BlockKind.MODULE, name = name, content = content)

    private fun pageHeader(title: String) = """
        <header class="page-header">
          <h1>${escape(title)}</h1>
          <p data-today></p>
        </header>
    """.trimIndent()

    private fun sectionHeader(section: Section, counted: List<String>, countText: String): String {
        val count = if (counted.isEmpty()) "" else "\n  <p data-count=\"${counted.joinToString(" ")}\" data-count-text=\"${escape(countText)}\"></p>"
        return """
            <header class="section-header" id="${section.id}">
              <h2>${escape(section.title)}</h2>$count
            </header>
        """.trimIndent()
    }

    private fun levelCard(level: Level, on: String, off: String): String {
        val id = level.entity
        val name = if (level.standIn) level.name else "{{ $id.friendly_name }}"
        val status = if (level.light) {
            "<span class=\"status\" data-on=\"${escape(on)}\" data-off=\"${escape(off)}\"></span>"
        } else {
            "<span class=\"status\">${level.shown}</span>"
        }
        val power = if (level.power) {
            "\n  <button class=\"power\" data-entity=\"$id\" data-action=\"${level.domain}.toggle\" aria-label=\"$name\"><i class=\"icon icon-power\"></i></button>"
        } else {
            ""
        }
        return """
            <div class="card level${if (level.light) " light" else ""}" data-entity="$id">
              <span class="fill" style="--level: ${level.value}; --min: ${level.min}; --max: ${level.max}"></span>
              <span class="fill live" aria-hidden="true"></span>
              <span class="badge"><i class="icon icon-${level.icon}"></i></span>
              <span class="text">
                <span class="name">$name</span>
                $status
              </span>
              <input type="range" min="${level.min}" max="${level.max}" step="${level.step}" value="${level.value}"
                     data-entity="$id" data-action="${level.action}" data-params='{"${level.parameter}": ${'$'}value}'
                     aria-label="$name · ${escape(level.label)}">$power
            </div>
        """.trimIndent()
    }

    private fun toggleTile(id: String, domain: String, on: String, off: String): String {
        val icon = when (domain) {
            "light" -> "bulb"
            "fan" -> "fan"
            "switch" -> "plug"
            else -> "toggle"
        }
        return """
            <button class="tile toggle" data-entity="$id" data-action="$domain.toggle" aria-label="{{ $id.friendly_name }}">
              <span class="badge"><i class="icon icon-$icon"></i></span>
              <span class="text">
                <span class="name">{{ $id.friendly_name }}</span>
                <span class="status" data-on="${escape(on)}" data-off="${escape(off)}"></span>
              </span>
            </button>
        """.trimIndent()
    }

    private fun sceneTile(id: String, domain: String, kind: String) = """
        <button class="tile starter" data-entity="$id" data-action="$domain.turn_on" aria-label="{{ $id.friendly_name }}">
          <span class="badge"><i class="icon icon-${if (domain == "scene") "scene" else "play"}"></i></span>
          <span class="text">
            <span class="name">{{ $id.friendly_name }}</span>
            <span class="status">${escape(kind)}</span>
          </span>
        </button>
    """.trimIndent()

    private fun sensorTile(title: String, close: String, readings: List<Pair<String, Boolean>>): String {
        val (first, firstUnit) = readings.first()
        val unit = if (firstUnit) " {{ $first.unit_of_measurement }}" else ""
        val rows = readings.joinToString("\n") { (id, hasUnit) ->
            val rowUnit = if (hasUnit) " {{ $id.unit_of_measurement }}" else ""
            "    <li><span>{{ $id.friendly_name }}</span><strong>{{ $id }}$rowUnit</strong></li>"
        }
        return """
            |<button class="tile" popovertarget="sheet-readings" aria-label="${escape(title)}">
            |  <span class="badge"><i class="icon icon-thermo"></i></span>
            |  <span class="text">
            |    <span class="name">{{ $first.friendly_name }}</span>
            |    <span class="status">{{ $first }}$unit</span>
            |  </span>
            |</button>
            |<div id="sheet-readings" class="sheet" popover>
            |  <h2>${escape(title)}</h2>
            |  <ul class="readings">
            |$rows
            |  </ul>
            |  <button class="pill" popovertarget="sheet-readings" popovertargetaction="hide">${escape(close)}</button>
            |</div>
        """.trimMargin()
    }

    private fun mediaCard(player: EntityState, context: Context): String {
        val text = context.resources
        val id = player.entityId
        return """
            <article class="card media" data-entity="$id">
              <div class="now">
                <span class="art"><i class="icon icon-music"></i><img src="{{ $id.entity_picture }}" alt=""></span>
                <span class="text">
                  <span class="name title">{{ $id.media_title }}</span>
                  <span class="status artist">{{ $id.media_artist }}</span>
                  <span class="name idle">${escape(text.getString(R.string.example_nothing_playing))}</span>
                  <span class="status idle">{{ $id.friendly_name }}</span>
                </span>
                <button class="play" data-entity="$id" data-action="media_player.media_play_pause"
                        aria-label="${escape(text.getString(R.string.example_play_pause))}">
                  <i class="icon icon-play"></i><i class="icon icon-pause"></i>
                </button>
              </div>
              <div class="timeline">
                <button class="skip" data-entity="$id" data-action="media_player.media_previous_track"
                        aria-label="${escape(text.getString(R.string.example_previous))}"><i class="icon icon-previous"></i></button>
                <span class="track"><span class="progress" data-progress="$id"></span></span>
                <button class="skip" data-entity="$id" data-action="media_player.media_next_track"
                        aria-label="${escape(text.getString(R.string.example_next))}"><i class="icon icon-next"></i></button>
              </div>
              <label class="volume">
                <i class="icon icon-volume"></i>
                <input type="range" min="0" max="1" step="0.01" value="{{ $id.volume_level }}"
                       data-entity="$id" data-action="media_player.volume_set" data-params='{"volume_level": ${'$'}value}'
                       aria-label="${escape(text.getString(R.string.example_volume))}">
              </label>
              <p class="where">{{ $id.friendly_name }}</p>
            </article>
        """.trimIndent()
    }

    private fun menu(sections: List<Section>, label: String): String {
        val items = sections.joinToString("\n") { section ->
            "  <a href=\"#${section.id}\"><span class=\"pill\"><i class=\"icon icon-${section.icon}\"></i></span><span>${escape(section.title)}</span></a>"
        }
        return "<nav class=\"dock\" aria-label=\"${escape(label)}\">\n$items\n</nav>"
    }

    private fun escape(text: String) = text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private fun EntityState.isNumber() = state.toDoubleOrNull() != null

    private fun EntityState.supports(feature: Int): Boolean =
        ((attributes["supported_features"] as? JsonPrimitive)?.contentOrNull?.toIntOrNull() ?: 0) and feature != 0

    private fun EntityState.dims(): Boolean {
        val modes = (attributes["supported_color_modes"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        return modes != null && modes.any { it != "onoff" }
    }

    private const val MAX_LIGHTS = 4
    private const val MAX_TOGGLES = 5
    private const val MAX_READINGS = 6
    private const val MAX_SCENES = 4
    private const val STAND_IN_TOGGLE = "input_boolean.example"
    private const val STAND_IN_LEVEL = "input_number.example"
    private const val STAND_IN_SENSOR = "sensor.example"
    private const val MEDIA_VOLUME_SET = 4
    private const val COVER_SET_POSITION = 4
    private const val FAN_SET_SPEED = 1

    /** Material Symbols paths, drawn by masks so that every icon takes the color of its text. */
    private val ICONS = mapOf(
        "bulb" to "M9 21c0 .55.45 1 1 1h4c.55 0 1-.45 1-1v-1H9v1zm3-19C8.14 2 5 5.14 5 9c0 2.38 1.19 4.47 3 5.74V17c0 .55.45 1 1 1h6c.55 " +
            "0 1-.45 1-1v-2.26c1.81-1.27 3-3.36 3-5.74 0-3.86-3.14-7-7-7z",
        "power" to "M13 3h-2v10h2V3zm4.83 2.17l-1.42 1.42C17.99 7.86 19 9.81 19 12c0 3.87-3.13 7-7 7s-7-3.13-7-7c0-2.19 1.01-4.14 " +
            "2.58-5.42L6.17 5.17C4.23 6.82 3 9.26 3 12c0 4.97 4.03 9 9 9s9-4.03 9-9c0-2.74-1.23-5.18-3.17-6.83z",
        "toggle" to "M17 7H7c-2.76 0-5 2.24-5 5s2.24 5 5 5h10c2.76 0 5-2.24 5-5s-2.24-5-5-5zm0 8c-1.66 0-3-1.34-3-3s1.34-3 3-3 3 1.34 " +
            "3 3-1.34 3-3 3z",
        "plug" to "M16 7V3h-2v4h-4V3H8v4h-.01C6.9 6.99 6 7.89 6 8.98v5.52L9.5 18v3h5v-3l3.5-3.51v-5.5c0-1.1-.9-2-2-2z",
        "fan" to "M14.5 17c0 1.65-1.35 3-3 3s-3-1.35-3-3h2c0 .55.45 1 1 1s1-.45 1-1-.45-1-1-1H2v-2h9.5c1.65 0 3 1.35 3 3zM19 6.5C19 " +
            "4.57 17.43 3 15.5 3S12 4.57 12 6.5h2c0-.83.67-1.5 1.5-1.5s1.5.67 1.5 1.5S16.33 8 15.5 8H2v2h13.5c1.93 0 3.5-1.57 " +
            "3.5-3.5zm-.5 4.5H2v2h16.5c.83 0 1.5.67 1.5 1.5s-.67 1.5-1.5 1.5v2c1.93 0 3.5-1.57 3.5-3.5S20.43 11 18.5 11z",
        "tune" to "M3 17v2h6v-2H3zM3 5v2h10V5H3zm10 16v-2h8v-2h-8v-2h-2v6h2zM7 9v2H3v2h4v2h2V9H7zm14 4v-2H11v2h10zm-6-4h2V7h4V5h-4V3h-2v6z",
        "thermo" to "M15 13V5c0-1.66-1.34-3-3-3S9 3.34 9 5v8c-1.21.91-2 2.37-2 4 0 2.76 2.24 5 5 5s5-2.24 5-5c0-1.63-.79-3.09-2-4zm-4-8c0-" +
            ".55.45-1 1-1s1 .45 1 1h-1v1h1v2h-1v1h1v2h-2V5z",
        "scene" to "M12 2C6.49 2 2 6.49 2 12s4.49 10 10 10c1.38 0 2.5-1.12 2.5-2.5 0-.61-.23-1.2-.64-1.67-.08-.1-.13-.21-.13-.33 0-.28" +
            ".22-.5.5-.5H16c3.31 0 6-2.69 6-6 0-4.96-4.49-9-10-9zm5.5 11c-.83 0-1.5-.67-1.5-1.5s.67-1.5 1.5-1.5 1.5.67 1.5 1.5-.67 " +
            "1.5-1.5 1.5zm-3-4c-.83 0-1.5-.67-1.5-1.5S13.67 6 14.5 6s1.5.67 1.5 1.5S15.33 9 14.5 9zM5 11.5c0-.83.67-1.5 1.5-1.5s1.5" +
            ".67 1.5 1.5S7.33 13 6.5 13 5 12.33 5 11.5zm6-4c0 .83-.67 1.5-1.5 1.5S8 8.33 8 7.5 8.67 6 9.5 6s1.5.67 1.5 1.5z",
        "music" to "M12 3v10.55c-.59-.34-1.27-.55-2-.55-2.21 0-4 1.79-4 4s1.79 4 4 4 4-1.79 4-4V7h4V3h-6z",
        "play" to "M8 5v14l11-7z",
        "pause" to "M6 19h4V5H6v14zm8-14v14h4V5h-4z",
        "previous" to "M6 6h2v12H6zm3.5 6l8.5 6V6z",
        "next" to "M6 18l8.5-6L6 6v12zM16 6v12h2V6h-2z",
        "volume" to "M3 9v6h4l5 5V4L7 9H3zm13.5 3c0-1.77-1.02-3.29-2.5-4.03v8.05c1.48-.73 2.5-2.25 2.5-4.02zM14 3.23v2.06c2.89.86 5 " +
            "3.54 5 6.71s-2.11 5.85-5 6.71v2.06c4.01-.91 7-4.49 7-8.77s-2.99-7.86-7-8.77z",
    )

    private val ICON_CSS = ICONS.entries.joinToString("\n") { (name, path) ->
        ".icon-$name { --icon: url(\"data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24'%3E%3Cpath " +
            "d='$path'/%3E%3C/svg%3E\"); }"
    }

    private val STYLESHEET = """
        /*
         * Home style: tiles, level cards, a media card, section headers and a menu bar, in calm tones that work by day
         * and by night. Surfaces stand out by their tone, and by a soft shadow in daylight; nothing has a border.
         * Copy any block below into a module of your own; the classes are the same everywhere.
         */
        :root {
          --page: #f2f0e9;
          --surface: #fbfaf6;
          --surface-on: #dbe8e2;
          --surface-warm: #f6e6c6;
          --fill-warm: #efd295;
          --fill-cool: #c9dfd6;
          --ink: #1d2a2b;
          --ink-muted: #5c6967;
          --badge: #e9e6dd;
          --badge-on: #2f5f5b;
          --on-badge-on: #f7f6f0;
          --badge-warm: #e0a23f;
          --on-badge-warm: #2f2006;
          --track: #e6e2d8;
          --accent: #2f5f5b;
          --sheet: #fbfaf6;
          --dock: #fbfaf6;
          --shadow: 0 1px 2px rgb(29 42 43 / 0.05), 0 6px 20px rgb(29 42 43 / 0.06);
          --dock-shadow: 0 -6px 24px rgb(29 42 43 / 0.07);
          --radius: 28px;
          --gap: 14px;
          font: 16px/1.45 system-ui, sans-serif;
          color: var(--ink);
          background: var(--page);
          scroll-behavior: smooth;
        }

        @media (prefers-color-scheme: dark) {
          :root {
            --page: #10191b;
            --surface: #1a2629;
            --surface-on: #1f3b37;
            --surface-warm: #3a3122;
            --fill-warm: #574427;
            --fill-cool: #26443f;
            --ink: #e5e6dd;
            --ink-muted: #a3afac;
            --badge: #26373a;
            --badge-on: #93c4b8;
            --on-badge-on: #0e2522;
            --badge-warm: #f0c672;
            --on-badge-warm: #2b1e05;
            --track: #2a3b3e;
            --accent: #93c4b8;
            --sheet: #1a2629;
            --dock: #172225;
            --shadow: none;
            --dock-shadow: none;
          }
        }

        body {
          background: var(--page);
        }

        /* Two columns on a phone, more where there is room; headers, cards and modules of your own span the row. */
        .board {
          grid-template-columns: repeat(2, minmax(0, 1fr));
          gap: var(--gap);
          padding: 8px 18px 120px;
        }

        .board > .module {
          grid-column: 1 / -1;
          min-width: 0;
        }

        .board > .module:has(> .tile) {
          grid-column: auto;
        }

        .board > .module:has(> .dock) {
          display: contents;
        }

        .board > .module:empty {
          display: none;
        }

        @media (min-width: 640px) {
          .board {
            grid-template-columns: repeat(4, minmax(0, 1fr));
          }

          .board > .module:has(> .card) {
            grid-column: span 2;
          }
        }

        /* A module that uses none of these blocks still becomes a card. */
        .board > .module:not(:has(> .tile, > .card, > .section-header, > .page-header, > .dock)) {
          padding: 22px;
          border-radius: var(--radius);
          background: var(--surface);
          box-shadow: var(--shadow);
        }

        h1, h2, p {
          margin: 0;
        }

        button {
          font: inherit;
          color: inherit;
          border: 0;
          background: none;
          padding: 0;
          cursor: pointer;
        }

        /* Icons */

        .icon {
          display: inline-block;
          flex: none;
          width: 22px;
          height: 22px;
          background: currentColor;
          -webkit-mask: var(--icon) center / contain no-repeat;
          mask: var(--icon) center / contain no-repeat;
        }

        /* ICONS */

        .badge {
          display: grid;
          place-items: center;
          width: 52px;
          height: 36px;
          border-radius: 999px;
          background: var(--badge);
          color: var(--ink-muted);
          transition: background 200ms ease-out, color 200ms ease-out;
        }

        .name {
          display: block;
          font-size: 15px;
          font-weight: 600;
          line-height: 20px;
        }

        .status {
          display: block;
          font-size: 13px;
          line-height: 18px;
          color: var(--ink-muted);
        }

        .status[data-off]::after {
          content: attr(data-off);
        }

        [data-state="on"] > .text > .status[data-on]::after {
          content: attr(data-on);
        }

        /* Headers */

        .page-header {
          padding: 20px 6px 6px;
        }

        .page-header h1 {
          font-size: 32px;
          font-weight: 500;
          line-height: 40px;
        }

        .page-header p {
          margin-top: 4px;
          color: var(--ink-muted);
        }

        .section-header {
          display: flex;
          align-items: baseline;
          justify-content: space-between;
          gap: 16px;
          padding: 22px 6px 2px;
          scroll-margin-top: calc(var(--balm-inset-top, 0px) + 12px);
        }

        .section-header h2 {
          font-size: 22px;
          font-weight: 600;
          line-height: 28px;
        }

        .section-header p {
          font-size: 14px;
          color: var(--ink-muted);
        }

        /* Tiles: tap to switch or to start */

        .tile {
          display: flex;
          flex-direction: column;
          justify-content: space-between;
          align-items: flex-start;
          gap: 18px;
          width: 100%;
          min-height: 132px;
          padding: 18px;
          border-radius: var(--radius);
          background: var(--surface);
          box-shadow: var(--shadow);
          text-align: left;
          transition: background 200ms ease-out, transform 120ms ease-out;
        }

        .tile .text {
          display: grid;
          gap: 2px;
          min-width: 0;
          max-width: 100%;
        }

        .tile .name {
          display: -webkit-box;
          -webkit-box-orient: vertical;
          -webkit-line-clamp: 2;
          overflow: hidden;
        }

        .tile[data-state="on"] {
          background: var(--surface-on);
        }

        .tile[data-state="on"] .badge {
          background: var(--badge-on);
          color: var(--on-badge-on);
        }

        .tile:active,
        .power:active,
        .play:active,
        .skip:active {
          transform: scale(0.96);
        }

        /* Level cards: drag anywhere on the card to set the level */

        .card {
          position: relative;
          overflow: hidden;
          border-radius: var(--radius);
          background: var(--surface);
          box-shadow: var(--shadow);
        }

        .level {
          display: flex;
          align-items: center;
          gap: 14px;
          min-height: 92px;
          padding: 18px 18px 18px 20px;
        }

        .level .fill {
          position: absolute;
          inset: 0 auto 0 0;
          width: calc((var(--level) - var(--min)) / (var(--max) - var(--min)) * 100%);
          background: var(--fill-cool);
          transition: width 240ms ease-out;
        }

        .level.light .fill {
          background: var(--fill-warm);
        }

        .level[data-state="off"] .fill,
        .level .fill.live,
        .level.dragging .fill {
          width: 0;
        }

        .level.dragging .fill.live {
          width: var(--live, 0%);
          transition: none;
        }

        .level .badge,
        .level .text {
          position: relative;
          pointer-events: none;
        }

        .level .text {
          flex: 1;
          min-width: 0;
        }

        .level .name {
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .level.light[data-state="on"] {
          background: var(--surface-warm);
        }

        .level.light[data-state="on"] .badge {
          background: var(--badge-warm);
          color: var(--on-badge-warm);
        }

        .level input[type="range"] {
          position: absolute;
          inset: 0;
          z-index: 1;
          width: 100%;
          height: 100%;
          margin: 0;
          opacity: 0;
          cursor: ew-resize;
        }

        .power {
          position: relative;
          z-index: 2;
          display: grid;
          place-items: center;
          width: 48px;
          height: 48px;
          border-radius: 999px;
          background: rgb(255 255 255 / 0.55);
          color: var(--ink);
          transition: transform 120ms ease-out;
        }

        @media (prefers-color-scheme: dark) {
          .power {
            background: rgb(255 255 255 / 0.08);
          }
        }

        /* Media card */

        .media {
          display: grid;
          gap: 18px;
          padding: 20px;
        }

        .media .now {
          display: flex;
          align-items: center;
          gap: 16px;
        }

        .media .art {
          position: relative;
          display: grid;
          place-items: center;
          flex: none;
          width: 64px;
          height: 64px;
          border-radius: 18px;
          overflow: hidden;
          background: var(--badge);
          color: var(--ink-muted);
        }

        .media .art img {
          position: absolute;
          inset: 0;
          width: 100%;
          height: 100%;
          object-fit: cover;
        }

        .media .art img[src=""] {
          display: none;
        }

        .media .text {
          flex: 1;
          min-width: 0;
        }

        .media .text > * {
          white-space: nowrap;
          overflow: hidden;
          text-overflow: ellipsis;
        }

        .media .idle,
        .media:is([data-state="playing"], [data-state="paused"]) .text > :not(.idle) {
          display: block;
        }

        .media .text > :not(.idle),
        .media:is([data-state="playing"], [data-state="paused"]) .idle {
          display: none;
        }

        .play {
          display: grid;
          place-items: center;
          flex: none;
          width: 64px;
          height: 48px;
          border-radius: 999px;
          background: var(--badge);
          color: var(--ink);
          transition: background 200ms ease-out, transform 120ms ease-out;
        }

        .play .icon-pause,
        .media[data-state="playing"] .play .icon-play {
          display: none;
        }

        .media[data-state="playing"] .play .icon-pause {
          display: inline-block;
        }

        .media[data-state="playing"] .play {
          background: var(--badge-on);
          color: var(--on-badge-on);
        }

        .timeline {
          display: flex;
          align-items: center;
          gap: 12px;
        }

        .skip {
          display: grid;
          place-items: center;
          flex: none;
          width: 44px;
          height: 44px;
          border-radius: 999px;
          color: var(--ink-muted);
        }

        .track {
          position: relative;
          flex: 1;
          height: 6px;
          border-radius: 3px;
          background: var(--track);
          overflow: hidden;
        }

        .progress {
          position: absolute;
          inset: 0 auto 0 0;
          width: 0;
          border-radius: 3px;
          background: var(--accent);
        }

        .volume {
          display: flex;
          align-items: center;
          gap: 14px;
          padding: 0 4px;
          color: var(--ink-muted);
        }

        .volume input[type="range"] {
          flex: 1;
          margin: 0;
          accent-color: var(--accent);
        }

        .media .where {
          padding: 0 4px;
          font-size: 13px;
          color: var(--ink-muted);
        }

        /* Sheet: a popup from the bottom */

        .sheet {
          inset: auto 0 0 0;
          width: 100%;
          max-width: 640px;
          margin: 0 auto;
          padding: 12px 24px calc(28px + var(--balm-inset-bottom, 0px));
          border: 0;
          border-radius: var(--radius) var(--radius) 0 0;
          background: var(--sheet);
          color: var(--ink);
          box-shadow: 0 -8px 40px rgb(0 0 0 / 0.18);
        }

        .sheet::before {
          content: "";
          display: block;
          width: 36px;
          height: 4px;
          margin: 4px auto 22px;
          border-radius: 2px;
          background: var(--ink-muted);
          opacity: 0.4;
        }

        .sheet:popover-open {
          animation: sheet-in 240ms ease-out;
        }

        .sheet::backdrop {
          background: rgb(16 25 27 / 0.32);
        }

        .sheet h2 {
          font-size: 22px;
          font-weight: 600;
        }

        .readings {
          display: grid;
          gap: 16px;
          margin: 22px 0 26px;
          padding: 0;
          list-style: none;
        }

        .readings li {
          display: flex;
          justify-content: space-between;
          gap: 16px;
        }

        .readings span {
          color: var(--ink-muted);
        }

        .pill {
          display: grid;
          place-items: center;
          min-height: 48px;
          padding: 0 24px;
          border-radius: 999px;
          background: var(--badge);
          color: var(--ink);
          font-weight: 500;
        }

        @keyframes sheet-in {
          from { transform: translateY(24px); opacity: 0; }
          to { transform: none; opacity: 1; }
        }

        /* Menu bar at the bottom */

        .dock {
          position: fixed;
          inset: auto 0 0 0;
          z-index: 10;
          display: flex;
          justify-content: space-around;
          gap: 8px;
          padding: 10px 16px calc(12px + var(--balm-inset-bottom, 0px));
          background: var(--dock);
          box-shadow: var(--dock-shadow);
        }

        .dock a {
          display: grid;
          justify-items: center;
          gap: 4px;
          min-width: 64px;
          color: var(--ink-muted);
          font-size: 12px;
          font-weight: 500;
          line-height: 16px;
          text-decoration: none;
        }

        .dock .pill {
          width: 56px;
          min-height: 32px;
          padding: 0;
          background: none;
          color: inherit;
          transition: background 200ms ease-out;
        }

        .dock a[aria-current="true"] {
          color: var(--ink);
        }

        .dock a[aria-current="true"] .pill {
          background: var(--surface-on);
        }

        @media (prefers-reduced-motion: reduce) {
          :root {
            scroll-behavior: auto;
          }

          .sheet:popover-open {
            animation: none;
          }
        }
    """.trimIndent().replace("/* ICONS */", ICON_CSS)

    private val SCRIPT = """
        // Home script: the details of the Home style that change by themselves. Each part stands on its own.

        // Lights show their brightness in percent while on.
        function showLevels() {
          for (const card of document.querySelectorAll(".level.light[data-entity]")) {
            const id = card.dataset.entity;
            const status = card.querySelector(".status");
            const show = () => {
              const brightness = ha.attr(id, "brightness");
              if (status && typeof brightness === "number") status.dataset.on = percent(brightness / 255);
              if (Date.now() - (card.balmMoved || 0) > 600) card.classList.remove("dragging");
            };
            show();
            ha.on(id, show);
          }
        }

        // While a finger is on a level card, its fill follows the finger, before Home Assistant answers.
        function followFinger() {
          document.addEventListener("input", (event) => {
            const input = event.target;
            const card = input.closest && input.closest(".level");
            if (!card || input.type !== "range") return;
            const share = (input.valueAsNumber - Number(input.min)) / (Number(input.max) - Number(input.min));
            card.style.setProperty("--live", Math.max(0, Math.min(1, share)) * 100 + "%");
            card.classList.add("dragging");
            card.balmMoved = Date.now();
            clearTimeout(card.balmSettle);
            card.balmSettle = setTimeout(() => card.classList.remove("dragging"), 4000);
          });
        }

        // The player's timeline moves on while it plays.
        function moveTimelines() {
          const bars = document.querySelectorAll("[data-progress]");
          if (!bars.length) return;
          const tick = () => {
            for (const bar of bars) {
              const player = ha.entity(bar.dataset.progress);
              const attributes = player ? player.attributes : {};
              const duration = attributes.media_duration;
              let position = attributes.media_position;
              if (typeof duration !== "number" || duration <= 0 || typeof position !== "number") {
                bar.style.width = "0";
                continue;
              }
              if (player.state === "playing" && attributes.media_position_updated_at) {
                position += (Date.now() - Date.parse(attributes.media_position_updated_at)) / 1000;
              }
              bar.style.width = Math.max(0, Math.min(1, position / duration)) * 100 + "%";
            }
          };
          tick();
          setInterval(tick, 1000);
        }

        // Section headers count what is on, for example "2 on".
        function countOn() {
          for (const line of document.querySelectorAll("[data-count]")) {
            const ids = line.dataset.count.split(" ").filter(Boolean);
            const show = () => {
              const on = ids.filter((id) => ha.state(id) === "on").length;
              line.textContent = (line.dataset.countText || "").replace("{n}", on);
            };
            show();
            ha.on(ids, show);
          }
        }

        // Today's date under the page's title.
        function showToday() {
          const line = document.querySelector("[data-today]");
          if (!line) return;
          const options = { weekday: "long", day: "numeric", month: "long" };
          line.textContent = new Intl.DateTimeFormat(document.documentElement.lang || undefined, options).format(new Date());
        }

        // The menu bar scrolls to its section and marks the one in view.
        function followMenu() {
          const links = Array.from(document.querySelectorAll(".dock a[href^='#']"));
          if (!links.length) return;
          const target = (link) => document.getElementById(link.getAttribute("href").slice(1));
          for (const link of links) {
            link.addEventListener("click", (event) => {
              const section = target(link);
              if (!section) return;
              event.preventDefault();
              section.scrollIntoView({ block: "start" });
              mark(link);
            });
          }
          const mark = (current) => links.forEach((link) => link.setAttribute("aria-current", String(link === current)));
          const pick = () => {
            let current = links[0];
            for (const link of links) {
              const section = target(link);
              if (section && section.getBoundingClientRect().top < innerHeight * 0.4) current = link;
            }
            if (innerHeight + scrollY >= document.documentElement.scrollHeight - 2) current = links[links.length - 1];
            mark(current);
          };
          let pending = false;
          addEventListener("scroll", () => {
            if (pending) return;
            pending = true;
            requestAnimationFrame(() => {
              pending = false;
              pick();
            });
          }, { passive: true });
          pick();
        }

        function percent(share) {
          return new Intl.NumberFormat(document.documentElement.lang || undefined, { style: "percent" }).format(share);
        }

        showLevels();
        followFinger();
        moveTimelines();
        countOn();
        showToday();
        followMenu();
    """.trimIndent()
}
