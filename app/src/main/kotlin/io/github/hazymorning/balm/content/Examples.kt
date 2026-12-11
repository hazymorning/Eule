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

/** The first dashboard: a stylesheet and modules made from the user's own entities. */
object Examples {
    private val switchDomains = listOf("light", "switch", "input_boolean", "fan")

    fun create(context: Context, catalog: Catalog): List<Block> {
        val text = context.resources
        val usable = catalog.entities.filter { it.state != "unavailable" && it.state != "unknown" }
            .ifEmpty { catalog.entities }
        val blocks = mutableListOf(Block(kind = BlockKind.STYLE, name = text.getString(R.string.example_style), content = STYLESHEET))

        val glance = usable.firstOrNull { it.domain == "sensor" && it.attribute("device_class") == "temperature" && it.isNumber() }
            ?: usable.firstOrNull { it.domain == "sensor" && it.isNumber() }
            ?: usable.firstOrNull { it.entityId == "sun.sun" }
            ?: usable.firstOrNull()
        if (glance != null) {
            blocks += module(text.getString(R.string.example_glance), glanceModule(glance.entityId))
        }

        val switch = switchDomains.firstNotNullOfOrNull { domain ->
            usable.firstOrNull { it.domain == domain && (it.state == "on" || it.state == "off") }
        }
        if (switch != null) {
            blocks += module(switch.friendlyName, switchModule(switch))
        }

        val slider = sliderFor(usable.filter { it.entityId != switch?.entityId }) ?: sliderFor(usable)
        if (slider != null) {
            val label = text.getString(slider.label)
            blocks += module(text.getString(R.string.example_slider, slider.entity.friendlyName, label), sliderModule(slider, label))
        }

        val listed = (usable.filter { it.domain == "sensor" && it.isNumber() } +
            usable.filter { it.domain == "binary_sensor" } +
            usable.filter { it.domain !in switchDomains && it.domain != "sensor" && it.domain != "binary_sensor" })
            .distinctBy { it.entityId }
            .take(POPUP_ENTRIES)
        if (listed.isNotEmpty()) {
            val title = text.getString(R.string.example_popup)
            blocks += module(
                title,
                popupModule(
                    title = title,
                    summary = text.getQuantityString(R.plurals.example_popup_summary, listed.size, listed.size),
                    open = text.getString(R.string.example_popup_open),
                    close = text.getString(R.string.example_popup_close),
                    entities = listed,
                ),
            )
        }
        return blocks
    }

    private fun module(name: String, content: String) = Block(kind = BlockKind.MODULE, name = name, content = content)

    private fun glanceModule(id: String) = """
        <p class="muted">{{ $id.friendly_name }}</p>
        <p class="big">{{ $id }}<span class="unit">{{ $id.unit_of_measurement }}</span></p>
    """.trimIndent()

    private fun switchModule(entity: EntityState): String {
        val id = entity.entityId
        return """
            <div class="row">
              <div class="stack">
                <h2>{{ $id.friendly_name }}</h2>
                <p class="muted">{{ $id }}</p>
              </div>
              <button class="switch" data-entity="$id" data-action="${entity.domain}.toggle" aria-label="{{ $id.friendly_name }}"></button>
            </div>
        """.trimIndent()
    }

    private class Slider(
        val entity: EntityState,
        val action: String,
        val parameter: String,
        val value: String,
        val min: String,
        val max: String,
        val step: String,
        val label: Int,
    )

    private fun sliderFor(entities: List<EntityState>): Slider? {
        entities.firstOrNull { it.domain == "light" && it.dims() }?.let {
            val id = it.entityId
            return Slider(it, "light.turn_on", "brightness", "{{ $id.brightness }}", "0", "255", "1", R.string.example_brightness)
        }
        entities.firstOrNull { it.domain == "input_number" || it.domain == "number" }?.let {
            val id = it.entityId
            return Slider(
                it, "${it.domain}.set_value", "value", "{{ $id }}",
                "{{ $id.min }}", "{{ $id.max }}", "{{ $id.step }}", R.string.example_value,
            )
        }
        entities.firstOrNull { it.domain == "media_player" && it.attributes.containsKey("volume_level") }?.let {
            val id = it.entityId
            return Slider(it, "media_player.volume_set", "volume_level", "{{ $id.volume_level }}", "0", "1", "0.01", R.string.example_volume)
        }
        entities.firstOrNull { it.domain == "cover" && it.attributes.containsKey("current_position") }?.let {
            val id = it.entityId
            return Slider(it, "cover.set_cover_position", "position", "{{ $id.current_position }}", "0", "100", "1", R.string.example_position)
        }
        entities.firstOrNull { it.domain == "fan" && it.attributes.containsKey("percentage") }?.let {
            val id = it.entityId
            return Slider(it, "fan.set_percentage", "percentage", "{{ $id.percentage }}", "0", "100", "1", R.string.example_speed)
        }
        return null
    }

    private fun sliderModule(slider: Slider, label: String): String {
        val id = slider.entity.entityId
        return """
            <h2>{{ $id.friendly_name }}</h2>
            <div class="row">
              <span class="muted">$label</span>
              <span>${slider.value}</span>
            </div>
            <input type="range" min="${slider.min}" max="${slider.max}" step="${slider.step}" value="${slider.value}"
                   data-entity="$id" data-action="${slider.action}" data-params='{"${slider.parameter}": ${'$'}value}'
                   aria-label="$label">
        """.trimIndent()
    }

    private fun popupModule(title: String, summary: String, open: String, close: String, entities: List<EntityState>): String {
        val items = entities.joinToString("\n") { entity ->
            val id = entity.entityId
            val unit = if (entity.attributes.containsKey("unit_of_measurement")) " {{ $id.unit_of_measurement }}" else ""
            "    <li><span>{{ $id.friendly_name }}</span><strong>{{ $id }}$unit</strong></li>"
        }
        return """
            |<div class="row">
            |  <div class="stack">
            |    <h2>$title</h2>
            |    <p class="muted">$summary</p>
            |  </div>
            |  <button class="pill" popovertarget="balm-details">$open</button>
            |</div>
            |<div id="balm-details" popover>
            |  <h2>$title</h2>
            |  <ul class="list">
            |$items
            |  </ul>
            |  <button class="pill" popovertarget="balm-details" popovertargetaction="hide">$close</button>
            |</div>
        """.trimMargin()
    }

    private fun EntityState.isNumber() = state.toDoubleOrNull() != null

    private fun EntityState.dims(): Boolean {
        val modes = (attributes["supported_color_modes"] as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }
        return modes != null && modes.any { it != "onoff" }
    }

    private const val POPUP_ENTRIES = 6

    private val STYLESHEET = """
        /* Calm colors, room to breathe, cards that stand out by their tone. */
        :root {
          --canvas: #f2f0e9;
          --card: #fbfaf6;
          --ink: #1d2a2b;
          --muted: #5e6b69;
          --accent: #2f5f5b;
          --on-accent: #f7f6f0;
          --soft: #dce7e1;
          --track: #e4e0d5;
          --shadow: 0 1px 2px rgb(29 42 43 / 0.05), 0 10px 30px rgb(29 42 43 / 0.07);
          --radius: 26px;
          font: 16px/1.5 system-ui, sans-serif;
          color: var(--ink);
          background: var(--canvas);
        }

        @media (prefers-color-scheme: dark) {
          :root {
            --canvas: #10191b;
            --card: #182427;
            --ink: #e5e6dd;
            --muted: #a3afac;
            --accent: #93c4b8;
            --on-accent: #0e2522;
            --soft: #243b3c;
            --track: #26383b;
            --shadow: none;
          }
        }

        body {
          background: var(--canvas);
        }

        .board {
          gap: 18px;
          padding: 28px 18px 120px;
        }

        .module {
          padding: 24px;
          border-radius: var(--radius);
          background: var(--card);
          box-shadow: var(--shadow);
        }

        h2 {
          margin: 0;
          font-size: 1.05rem;
          font-weight: 600;
        }

        p {
          margin: 0;
        }

        .muted {
          color: var(--muted);
        }

        .stack {
          display: grid;
          gap: 4px;
        }

        .row {
          display: flex;
          align-items: center;
          justify-content: space-between;
          gap: 16px;
          min-height: 48px;
        }

        .big {
          margin-top: 8px;
          font-size: 2.6rem;
          font-weight: 300;
          line-height: 1.1;
        }

        .unit {
          margin-left: 6px;
          font-size: 1.1rem;
          color: var(--muted);
        }

        button {
          font: inherit;
          color: inherit;
          border: 0;
          cursor: pointer;
        }

        [data-action] {
          transition: transform 120ms ease-out;
        }

        [data-action]:active {
          transform: scale(0.96);
        }

        .switch {
          position: relative;
          flex: none;
          width: 60px;
          height: 36px;
          border-radius: 18px;
          background: var(--track);
          transition: background 200ms ease-out, transform 120ms ease-out;
        }

        .switch::after {
          content: "";
          position: absolute;
          top: 5px;
          left: 5px;
          width: 26px;
          height: 26px;
          border-radius: 50%;
          background: var(--card);
          box-shadow: 0 1px 3px rgb(0 0 0 / 0.15);
          transition: transform 200ms ease-out;
        }

        .switch[data-state="on"] {
          background: var(--accent);
        }

        .switch[data-state="on"]::after {
          transform: translateX(24px);
          background: var(--on-accent);
        }

        input[type="range"] {
          width: 100%;
          margin: 16px 0 0;
          accent-color: var(--accent);
        }

        .pill {
          min-height: 44px;
          padding: 10px 20px;
          border-radius: 999px;
          background: var(--soft);
        }

        [popover] {
          width: min(92vw, 440px);
          padding: 28px;
          border: 0;
          border-radius: 30px;
          background: var(--card);
          color: var(--ink);
          box-shadow: 0 24px 64px rgb(0 0 0 / 0.22);
        }

        [popover]::backdrop {
          background: rgb(16 25 27 / 0.35);
        }

        .list {
          display: grid;
          gap: 14px;
          margin: 20px 0 24px;
          padding: 0;
          list-style: none;
        }

        .list li {
          display: flex;
          justify-content: space-between;
          gap: 16px;
        }
    """.trimIndent()
}
