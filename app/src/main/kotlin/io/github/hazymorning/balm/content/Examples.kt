package io.github.hazymorning.balm.content

import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.content.Cards.deviceClass
import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.Catalog
import io.github.hazymorning.balm.ha.EntityState

/**
 * The first dashboard, in the manner of a home app: the Home style, its script, and modules made from the user's own
 * entities. A row of chips at the top leads to its views: favorites, all devices, lighting, climate and cameras.
 * Everything comes as ordinary blocks, to keep, change or copy from.
 */
object Examples {
    fun create(texts: Cards.Texts, catalog: Catalog, home: String?): List<Block> {
        val usable = catalog.entities.filter { it.state != "unavailable" && it.state != "unknown" }.ifEmpty { catalog.entities }
        val modules = mutableListOf<Block>()
        fun add(name: String, content: String, vararg views: String) {
            modules += module(name, if (views.isEmpty()) content else Cards.inViews(content, views.toList()))
        }

        val lights = usable.filter { it.domain == "light" }.take(MAX_AREA)
        val thermostats = usable.filter { it.domain == "climate" }.take(MAX_THERMOSTATS)
        val numbers = usable.filter { it.domain == "sensor" && it.state.toDoubleOrNull() != null }
        val readings = numbers.filter { it.deviceClass() in ROOM_READINGS }.ifEmpty { numbers }.take(MAX_READINGS)
        val cameras = usable.filter { it.domain == "camera" }.take(MAX_CAMERAS)
        // Switches first, then helpers and fans, so that a home with many fans still shows its switches.
        val toggles = TOGGLES.flatMap { domain -> usable.filter { it.domain == domain && (it.state == "on" || it.state == "off") } }
        val players = usable.filter { it.domain == "media_player" }
        val starters = usable.filter { it.domain == "scene" } + usable.filter { it.domain == "script" }

        val title = home?.takeIf { it.isNotBlank() } ?: texts.string(R.string.example_home)
        add(texts.string(R.string.example_title), Cards.header(title))

        val views = mutableListOf(
            Cards.View(FAVORITES, texts.string(R.string.example_favorites), "star"),
            Cards.View(DEVICES, texts.string(R.string.example_all_devices), "devices"),
        )
        if (lights.isNotEmpty()) {
            views += Cards.View(LIGHTING, texts.string(R.string.example_lighting), "lightbulb", "lighting", Cards.countOn(lights.map { it.entityId }, texts))
        }
        if (thermostats.isNotEmpty() || readings.isNotEmpty()) {
            val first = readings.firstOrNull { it.deviceClass() == "temperature" }
            val status = first?.let { "<span class=\"status\" data-reading=\"${it.entityId}\"></span>" }.orEmpty()
            views += Cards.View(CLIMATE, texts.string(R.string.example_climate), "thermostat", "climate", status)
        }
        if (cameras.isNotEmpty()) {
            views += Cards.View(CAMERAS, texts.string(R.string.example_cameras), "camera", "cameras", "<span class=\"status\">${Cards.escape(texts.cameras(cameras.size))}</span>")
        }
        val viewsLabel = texts.string(R.string.example_views)
        add(viewsLabel, Cards.views(viewsLabel, views))

        // Favorites: a few of each kind.
        var favorites = 0
        lights.take(MAX_LIGHTS).forEach { add(it.friendlyName, Cards.light(it, texts), FAVORITES).also { favorites++ } }
        thermostats.take(1).forEach { add(it.friendlyName, Cards.climate(it, texts), FAVORITES).also { favorites++ } }
        toggles.take(MAX_TOGGLES).forEach { add(it.friendlyName, Cards.toggle(it, texts), FAVORITES).also { favorites++ } }
        readings.take(MAX_READING_TILES).forEach { add(it.friendlyName, Cards.reading(it, texts), FAVORITES).also { favorites++ } }
        if (favorites == 0) {
            add(
                texts.string(R.string.example_stand_in_name),
                "<!-- ${texts.string(R.string.example_stand_in)} -->\n" + Cards.toggle(EntityState(STAND_IN_TOGGLE, "off"), texts),
                FAVORITES,
            )
        }
        cameras.firstOrNull()?.let { add(it.friendlyName, Cards.camera(it), FAVORITES) }
        // The player that plays, or else the first that is on, or else any.
        val player = players.firstOrNull { it.state == "playing" } ?: players.firstOrNull { it.state != "off" } ?: players.firstOrNull()
        if (player != null) {
            val media = texts.string(R.string.example_media)
            add(media, Cards.sectionTitle(MEDIA, media), FAVORITES)
            add(player.friendlyName, Cards.media(player, texts), FAVORITES)
        }
        if (starters.isNotEmpty()) {
            val scenes = texts.string(R.string.example_scenes)
            add(scenes, Cards.sectionTitle(SCENES, scenes), FAVORITES)
            starters.take(MAX_SCENES).forEach { add(it.friendlyName, Cards.starter(it, texts), FAVORITES) }
        }

        // All devices, by kind, as the home does not tell its rooms here; lighting and climate show their part of it.
        if (lights.isNotEmpty()) {
            add(texts.string(R.string.example_lighting), Cards.sectionTitle("all-lights", texts.string(R.string.example_lighting)), DEVICES)
            lights.forEach { add(it.friendlyName, Cards.light(it, texts), DEVICES, LIGHTING) }
            val all = lights.joinToString(", ") { "\"${it.entityId}\"" }
            add(
                texts.string(R.string.example_turn_all_off),
                "<button class=\"action\" data-action=\"light.turn_off\" data-params='{\"entity_id\": [$all]}'>" +
                    "${Cards.escape(texts.turnAllOff)}</button>",
                LIGHTING,
            )
        }
        val switches = toggles.take(MAX_ALL)
        if (switches.isNotEmpty()) {
            add(texts.string(R.string.example_switches), Cards.sectionTitle("all-switches", texts.string(R.string.example_switches)), DEVICES)
            switches.forEach { add(it.friendlyName, Cards.toggle(it, texts), DEVICES) }
        }
        if (thermostats.isNotEmpty() || readings.isNotEmpty()) {
            add(texts.string(R.string.example_climate), Cards.sectionTitle("all-climate", texts.string(R.string.example_climate)), DEVICES)
            thermostats.forEach { add(it.friendlyName, Cards.climate(it, texts), DEVICES, CLIMATE) }
            readings.forEach { add(it.friendlyName, Cards.reading(it, texts), DEVICES, CLIMATE) }
        }
        if (players.isNotEmpty()) {
            add(texts.string(R.string.example_media), Cards.sectionTitle("all-media", texts.string(R.string.example_media)), DEVICES)
            players.take(MAX_ALL).forEach { add(it.friendlyName, Cards.device(it, texts, "speaker"), DEVICES) }
        }
        if (cameras.isNotEmpty()) {
            add(texts.string(R.string.example_cameras), Cards.sectionTitle("all-cameras", texts.string(R.string.example_cameras)), DEVICES)
            cameras.forEach { add(it.friendlyName, Cards.camera(it), DEVICES, CAMERAS) }
        }
        if (starters.isNotEmpty()) {
            add(texts.string(R.string.example_scenes), Cards.sectionTitle("all-scenes", texts.string(R.string.example_scenes)), DEVICES)
            starters.take(MAX_ALL).forEach { add(it.friendlyName, Cards.starter(it, texts), DEVICES) }
        }

        return listOf(
            Block(kind = BlockKind.STYLE, name = texts.string(R.string.example_style), content = HomeStyle.STYLESHEET),
            Block(kind = BlockKind.SCRIPT, name = texts.string(R.string.example_script), content = HomeStyle.SCRIPT),
        ) + modules
    }

    private fun module(name: String, content: String) = Block(kind = BlockKind.MODULE, name = name, content = content)

    private const val FAVORITES = "favorites"
    private const val DEVICES = "devices"
    private const val LIGHTING = "lighting"
    private const val CLIMATE = "climate"
    private const val CAMERAS = "cameras"
    private const val MEDIA = "media"
    private const val SCENES = "scenes"
    private val TOGGLES = listOf("switch", "input_boolean", "fan")
    private val ROOM_READINGS = setOf("temperature", "humidity")
    private const val MAX_LIGHTS = 4
    private const val MAX_TOGGLES = 4
    private const val MAX_READING_TILES = 2
    private const val MAX_AREA = 12
    private const val MAX_ALL = 8
    private const val MAX_THERMOSTATS = 3
    private const val MAX_READINGS = 6
    private const val MAX_CAMERAS = 4
    private const val MAX_SCENES = 4
    private const val STAND_IN_TOGGLE = "input_boolean.example"
}
