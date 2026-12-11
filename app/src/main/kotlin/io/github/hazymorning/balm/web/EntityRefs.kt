package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.Catalog
import io.github.hazymorning.balm.data.Library
import io.github.hazymorning.balm.ha.EntityIdPattern

/** Finds the entities that modules and scripts use, so that exactly those are followed. */
object EntityRefs {
    private val placeholder = Regex("""\{\{\s*([a-z0-9_]+\.[a-z0-9_]+)""")
    private val entityAttribute = Regex("""data-entity\s*=\s*["']?\s*([a-z0-9_]+\.[a-z0-9_]+)""")
    private val mention = Regex("""(?<![\w.$])([a-z0-9_]+)\.([a-z0-9_]+)(?![\w(])""")

    /** Entity domains of Home Assistant, used until the server's own list is known. */
    val commonDomains = setOf(
        "alarm_control_panel", "automation", "binary_sensor", "button", "calendar", "camera", "climate", "counter",
        "cover", "date", "datetime", "device_tracker", "event", "fan", "humidifier", "image", "input_boolean",
        "input_button", "input_datetime", "input_number", "input_select", "input_text", "lawn_mower", "light",
        "lock", "media_player", "number", "person", "remote", "scene", "script", "select", "sensor", "siren", "sun",
        "switch", "text", "time", "timer", "todo", "update", "vacuum", "valve", "water_heater", "weather", "zone",
    )

    fun inModule(html: String, catalog: Catalog?): Set<String> = buildSet {
        placeholder.findAll(html).forEach { add(it.groupValues[1]) }
        entityAttribute.findAll(html).forEach { add(it.groupValues[1]) }
        addAll(mentioned(html, catalog))
    }.filterTo(HashSet()) { EntityIdPattern.matches(it) }

    /** Scripts name entities in strings; anything shaped like an ID in a known domain counts. */
    fun inScript(source: String, catalog: Catalog?): Set<String> = mentioned(source, catalog)

    fun inLibrary(library: Library, catalog: Catalog?): Set<String> = buildSet {
        library.enabled(BlockKind.MODULE).forEach { addAll(inModule(it.content, catalog)) }
        library.enabled(BlockKind.SCRIPT).forEach { addAll(inScript(it.content, catalog)) }
    }

    private fun mentioned(source: String, catalog: Catalog?): Set<String> {
        val domains = catalog?.domains?.takeIf { it.isNotEmpty() } ?: commonDomains
        return mention.findAll(source)
            .filter { it.groupValues[1] in domains }
            .map { it.value }
            .filter { EntityIdPattern.matches(it) }
            .filter { catalog == null || catalog.entity(it) != null }
            .toSet()
    }
}
