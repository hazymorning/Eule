package io.github.hazymorning.balm.content

import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.content.Cards.deviceClass
import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.Catalog
import io.github.hazymorning.balm.ha.EntityState

/**
 * The first dashboard: the Home style, its script, and modules made from the user's own entities: a title, a row of
 * areas, favorite tiles, the player, the scenes and a menu bar. Everything comes as ordinary blocks, to keep, change
 * or copy from.
 */
object Examples {
    fun create(texts: Cards.Texts, catalog: Catalog, home: String?): List<Block> {
        val usable = catalog.entities.filter { it.state != "unavailable" && it.state != "unknown" }.ifEmpty { catalog.entities }
        val modules = mutableListOf<Block>()
        val menu = mutableListOf<Cards.MenuItem>()

        val title = home?.takeIf { it.isNotBlank() } ?: texts.string(R.string.example_home)
        modules += module(texts.string(R.string.example_title), Cards.header(title))

        val lights = usable.filter { it.domain == "light" }
        val thermostats = usable.filter { it.domain == "climate" }
        val numbers = usable.filter { it.domain == "sensor" && it.state.toDoubleOrNull() != null }
        val readings = numbers.filter { it.deviceClass() in ROOM_READINGS }.ifEmpty { numbers }
        val cameras = usable.filter { it.domain == "camera" }

        val lighting = lights.takeIf { it.isNotEmpty() }?.let { texts.string(R.string.example_lighting) to it.take(MAX_AREA) }
        val climate = if (thermostats.isEmpty() && readings.isEmpty()) {
            null
        } else {
            Triple(texts.string(R.string.example_climate), thermostats.take(MAX_THERMOSTATS), readings.take(MAX_READINGS))
        }
        val watching = cameras.takeIf { it.isNotEmpty() }?.let { texts.string(R.string.example_cameras) to it.take(MAX_CAMERAS) }
        if (lighting != null || climate != null || watching != null) {
            val areas = texts.string(R.string.example_areas)
            modules += module(areas, Cards.areas(areas, lighting, climate, watching, texts))
        }

        val favorites = texts.string(R.string.example_favorites)
        modules += module(favorites, Cards.sectionTitle(FAVORITES, favorites))
        menu += Cards.MenuItem(FAVORITES, "home", favorites)
        val tiles = mutableListOf<Block>()
        lights.take(MAX_LIGHTS).forEach { tiles += module(it.friendlyName, Cards.light(it, texts)) }
        thermostats.take(1).forEach { tiles += module(it.friendlyName, Cards.climate(it, texts)) }
        // Switches first, then helpers and fans, so that a home with many fans still shows its switches.
        TOGGLES.flatMap { domain -> usable.filter { it.domain == domain && (it.state == "on" || it.state == "off") } }
            .take(MAX_TOGGLES)
            .forEach { tiles += module(it.friendlyName, Cards.toggle(it, texts)) }
        readings.take(MAX_READING_TILES).forEach { tiles += module(it.friendlyName, Cards.reading(it, texts)) }
        if (tiles.isEmpty()) {
            val standIn = EntityState(STAND_IN_TOGGLE, "off")
            tiles += module(
                texts.string(R.string.example_stand_in_name),
                "<!-- ${texts.string(R.string.example_stand_in)} -->\n" + Cards.toggle(standIn, texts),
            )
        }
        modules += tiles
        cameras.firstOrNull()?.let { modules += module(it.friendlyName, Cards.camera(it)) }

        // The player that plays, or else the first that is on, or else any.
        val players = usable.filter { it.domain == "media_player" }
        val player = players.firstOrNull { it.state == "playing" } ?: players.firstOrNull { it.state != "off" } ?: players.firstOrNull()
        if (player != null) {
            val media = texts.string(R.string.example_media)
            modules += module(media, Cards.sectionTitle(MEDIA, media))
            modules += module(player.friendlyName, Cards.media(player, texts))
            menu += Cards.MenuItem(MEDIA, "music", media)
        }

        val starters = (usable.filter { it.domain == "scene" } + usable.filter { it.domain == "script" }).take(MAX_SCENES)
        if (starters.isNotEmpty()) {
            val scenes = texts.string(R.string.example_scenes)
            modules += module(scenes, Cards.sectionTitle(SCENES, scenes))
            starters.forEach { modules += module(it.friendlyName, Cards.starter(it, texts)) }
            menu += Cards.MenuItem(SCENES, "palette", scenes)
        }

        if (menu.size > 1) {
            val label = texts.string(R.string.example_menu)
            modules += module(label, Cards.menu(menu, label))
        }

        return listOf(
            Block(kind = BlockKind.STYLE, name = texts.string(R.string.example_style), content = HomeStyle.STYLESHEET),
            Block(kind = BlockKind.SCRIPT, name = texts.string(R.string.example_script), content = HomeStyle.SCRIPT),
        ) + modules
    }

    private fun module(name: String, content: String) = Block(kind = BlockKind.MODULE, name = name, content = content)

    private const val FAVORITES = "favorites"
    private const val MEDIA = "media"
    private const val SCENES = "scenes"
    private val TOGGLES = listOf("switch", "input_boolean", "fan")
    private val ROOM_READINGS = setOf("temperature", "humidity")
    private const val MAX_LIGHTS = 4
    private const val MAX_TOGGLES = 4
    private const val MAX_READING_TILES = 2
    private const val MAX_AREA = 12
    private const val MAX_THERMOSTATS = 2
    private const val MAX_READINGS = 6
    private const val MAX_CAMERAS = 4
    private const val MAX_SCENES = 4
    private const val STAND_IN_TOGGLE = "input_boolean.example"
}
