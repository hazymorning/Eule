package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.ha.Area
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.Rooms
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonArray
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExamplesTest {
    private fun entity(id: String, state: String, vararg attributes: Pair<String, Any?>) =
        EntityState(id, state, JsonObject(attributes.associate { (key, value) -> key to json(value) }))

    private fun json(value: Any?): JsonElement = when (value) {
        null -> JsonNull
        is String -> JsonPrimitive(value)
        is Number -> JsonPrimitive(value)
        is Boolean -> JsonPrimitive(value)
        is List<*> -> JsonArray(value.map(::json))
        else -> error("no JSON for $value")
    }

    private fun temperature(id: String, name: String, value: String) =
        entity(id, value, "friendly_name" to name, "device_class" to "temperature", "unit_of_measurement" to "°C", "state_class" to "measurement")

    private fun humidity(id: String, name: String, value: String) =
        entity(id, value, "friendly_name" to name, "device_class" to "humidity", "unit_of_measurement" to "%", "state_class" to "measurement")

    // Three rooms, the bedroom without a picture, and some things in no room.
    private val home = listOf(
        entity(
            "light.living_room", "on", "friendly_name" to "Living Room Lights", "supported_color_modes" to listOf("color_temp"),
            "entity_id" to listOf("light.living_room_ceiling", "light.floor_lamp", "light.reading_lamp"), "brightness" to 160,
        ),
        entity(
            "light.living_room_ceiling", "on", "friendly_name" to "Living Room Ceiling", "supported_color_modes" to listOf("color_temp", "xy"),
            "color_mode" to "color_temp", "brightness" to 180, "color_temp_kelvin" to 2700, "min_color_temp_kelvin" to 2200, "max_color_temp_kelvin" to 6500,
        ),
        entity("light.floor_lamp", "on", "friendly_name" to "Floor Lamp", "supported_color_modes" to listOf("brightness"), "brightness" to 90),
        entity("light.reading_lamp", "off", "friendly_name" to "Reading Lamp", "supported_color_modes" to listOf("brightness")),
        entity(
            "media_player.living_room_tv", "on", "friendly_name" to "Living Room TV", "device_class" to "tv", "app_name" to "Netflix",
            "supported_features" to 21437, "volume_level" to 0.2,
        ),
        entity(
            "media_player.living_room_speaker", "playing", "friendly_name" to "Living Room Speaker", "media_title" to "Slow Morning",
            "media_artist" to "The Quiet Rooms", "entity_picture" to "/api/media_player_proxy/media_player.living_room_speaker?token=abc",
            "media_duration" to 480, "media_position" to 120, "supported_features" to 152511, "volume_level" to 0.35,
        ),
        entity(
            "climate.living_room", "heat", "friendly_name" to "Living Room Thermostat", "current_temperature" to 20.5, "temperature" to 21.5,
            "hvac_action" to "heating", "hvac_modes" to listOf("heat", "off"), "preset_modes" to listOf("eco", "comfort"), "preset_mode" to "comfort",
            "min_temp" to 7, "max_temp" to 30,
        ),
        temperature("sensor.living_room_temperature", "Living Room Temperature", "21.4"),
        humidity("sensor.living_room_humidity", "Living Room Humidity", "48"),
        entity("binary_sensor.living_room_window", "off", "friendly_name" to "Living Room Window", "device_class" to "window"),
        entity("fan.living_room_fan", "on", "friendly_name" to "Living Room Fan", "percentage" to 33, "percentage_step" to 33.33, "oscillating" to false),
        entity("scene.living_room_evening", "2026-12-12T17:00:00+00:00", "friendly_name" to "Living Room Evening", "id" to "1001"),
        entity("scene.living_room_movie", "unknown", "friendly_name" to "Living Room Movie Night", "id" to "1002"),
        entity("light.kitchen_ceiling", "on", "friendly_name" to "Kitchen Ceiling", "supported_color_modes" to listOf("brightness"), "brightness" to 230),
        entity("light.kitchen_counter", "off", "friendly_name" to "Kitchen Counter", "supported_color_modes" to listOf("onoff")),
        entity(
            "media_player.kitchen_speaker", "paused", "friendly_name" to "Kitchen Speaker", "media_title" to "Morning Edition",
            "media_artist" to "The Newsroom", "supported_features" to 152511, "volume_level" to 0.25,
        ),
        temperature("sensor.kitchen_temperature", "Kitchen Temperature", "22.1"),
        humidity("sensor.kitchen_humidity", "Kitchen Humidity", "55"),
        entity("binary_sensor.kitchen_window", "on", "friendly_name" to "Kitchen Window", "device_class" to "window"),
        entity("switch.coffee_machine", "off", "friendly_name" to "Coffee Machine"),
        entity("light.bedroom_ceiling", "off", "friendly_name" to "Bedroom Ceiling", "supported_color_modes" to listOf("color_temp")),
        entity("light.bedside_lamp", "on", "friendly_name" to "Bedside Lamp", "supported_color_modes" to listOf("hs", "color_temp"), "brightness" to 60),
        temperature("sensor.bedroom_temperature", "Bedroom Temperature", "19.2"),
        entity("cover.bedroom_blinds", "open", "friendly_name" to "Bedroom Blinds", "current_position" to 60, "supported_features" to 15),
        entity("scene.bedroom_night", "unknown", "friendly_name" to "Bedroom Night"),
        entity(
            "weather.home", "cloudy", "friendly_name" to "Forecast Home", "temperature" to 7.5, "temperature_unit" to "°C", "humidity" to 81,
            "wind_speed" to 14.4, "wind_speed_unit" to "km/h", "pressure" to 1016, "pressure_unit" to "hPa", "cloud_coverage" to 75,
        ),
        entity("person.alex", "home", "friendly_name" to "Alex"),
        entity("person.sam", "not_home", "friendly_name" to "Sam"),
        entity("calendar.family", "off", "friendly_name" to "Family", "message" to "Dentist", "start_time" to "2026-12-14 10:00:00", "end_time" to "2026-12-14 11:00:00"),
        entity("vacuum.robot", "docked", "friendly_name" to "Robot", "battery_level" to 100),
        entity("lock.front_door", "locked", "friendly_name" to "Front Door", "supported_features" to 0),
        temperature("sensor.outdoor_temperature", "Outdoor Temperature", "7.4"),
        entity("script.good_night", "off", "friendly_name" to "Good Night", "last_triggered" to null),
        entity("camera.front_door", "idle", "friendly_name" to "Front Door Camera", "entity_picture" to "/api/camera_proxy/camera.front_door?token=abc"),
        entity("automation.morning", "on", "friendly_name" to "Morning"),
        entity("todo.shopping_list", "11", "friendly_name" to "Shopping List", "supported_features" to 15),
        entity("todo.ideas", "2", "friendly_name" to "Ideas", "supported_features" to 15),
        // Hidden by Home Assistant, for diagnostics, unavailable: none of these shows.
        entity("light.helper", "on", "friendly_name" to "Helper Light", "supported_color_modes" to listOf("brightness")),
        entity("sensor.living_room_signal", "-60", "friendly_name" to "Living Room Signal", "unit_of_measurement" to "dBm"),
        entity("switch.broken", "unavailable", "friendly_name" to "Broken Switch"),
    )

    private val catalog = Catalog(home.sortedBy { it.entityId })

    // The actions the style's script calls by name.
    private val actions = setOf(
        "toggle", "turn_on", "volume_set", "set_percentage", "set_cover_position", "set_temperature", "oscillate", "get_forecasts",
        "get_events", "trigger", "set_preset_mode", "set_hvac_mode", "media_previous_track", "media_play_pause", "media_next_track",
        "select_source", "open_cover", "stop_cover", "close_cover", "lock", "unlock", "open", "start", "pause", "return_to_base",
        "decrement", "increment", "reset", "cancel", "get_items", "update_item", "add_item", "shuffle_set", "repeat_set", "volume_mute",
        "join", "unjoin",
    )

    private val registry = Rooms.of(
        buildJsonArray {
            add(buildJsonObject { put("area_id", "living_room"); put("name", "Living Room"); put("picture", "/api/image/serve/living_room/original") })
            add(buildJsonObject { put("area_id", "kitchen"); put("name", "Kitchen"); put("picture", "/api/image/serve/kitchen/original") })
            add(buildJsonObject { put("area_id", "bedroom"); put("name", "Bedroom"); put("picture", null as String?) })
        },
        buildJsonArray {
            add(buildJsonObject { put("id", "tv"); put("area_id", "living_room") })
            add(buildJsonObject { put("id", "climate_sensor"); put("area_id", "kitchen") })
        },
        buildJsonObject {
            put("entities", buildJsonArray {
                val own = mapOf(
                    "living_room" to listOf(
                        "light.living_room", "light.living_room_ceiling", "light.floor_lamp", "light.reading_lamp", "media_player.living_room_speaker",
                        "climate.living_room", "sensor.living_room_temperature", "sensor.living_room_humidity", "binary_sensor.living_room_window",
                        "fan.living_room_fan", "scene.living_room_evening", "scene.living_room_movie",
                    ),
                    "kitchen" to listOf("light.kitchen_ceiling", "light.kitchen_counter", "media_player.kitchen_speaker", "binary_sensor.kitchen_window", "switch.coffee_machine"),
                    "bedroom" to listOf("light.bedroom_ceiling", "light.bedside_lamp", "sensor.bedroom_temperature", "cover.bedroom_blinds", "scene.bedroom_night"),
                )
                for ((area, ids) in own) for (id in ids) add(buildJsonObject { put("ei", id); put("ai", area) })
                add(buildJsonObject { put("ei", "media_player.living_room_tv"); put("di", "tv") })
                add(buildJsonObject { put("ei", "sensor.kitchen_temperature"); put("di", "climate_sensor") })
                add(buildJsonObject { put("ei", "sensor.kitchen_humidity"); put("di", "climate_sensor") })
                add(buildJsonObject { put("ei", "light.helper"); put("ai", "living_room"); put("hb", true) })
                add(buildJsonObject { put("ei", "sensor.living_room_signal"); put("ai", "living_room"); put("ec", 1) })
            })
        },
    )

    private fun texts(folder: String): Cards.Texts {
        val values = Regex("""<string name="(\w+)"[^>]*>(.*?)</string>""", RegexOption.DOT_MATCHES_ALL)
            .findAll(File("src/main/res/$folder/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2].replace("\\'", "'").replace("&lt;", "<").replace("&amp;", "&") }
        val english = if (folder == "values") values else Regex("""<string name="(\w+)"[^>]*>(.*?)</string>""").findAll(File("src/main/res/values/strings.xml").readText())
            .associate { it.groupValues[1] to it.groupValues[2] }
        val names = R.string::class.java.fields.associate { it.getInt(null) to it.name }
        return Cards.Texts { id -> names.getValue(id).let { values[it] ?: english.getValue(it) } }
    }

    private val english = texts("values")

    private fun modules(blocks: List<Block>) = blocks.filter { it.kind == BlockKind.MODULE }

    private fun page(blocks: List<Block>) = modules(blocks).joinToString("\n") { it.content }

    private fun values(html: String, attribute: String) = Regex("""\s$attribute="([^"]*)"""").findAll(html).map { it.groupValues[1] }.toList()

    private fun named(html: String): Set<String> {
        val lists = listOf(
            "data-entity", "data-fav", "data-favorites", "data-count", "data-info", "data-players", "data-person", "data-camera", "data-today",
            "data-forecast", "data-temperature", "data-humidity", "data-windows", "data-vacuums", "data-people", "data-outside", "data-weather",
            "data-todo",
        ).flatMap { values(html, it) }.flatMap { it.split(' ') }
        val shown = values(html, "data-show").map { it.substringBefore(' ').substringBefore(':') }
        val placeholders = Regex("""\{\{\s*(\w+\.\w+)""").findAll(html).map { it.groupValues[1] }.toList()
        return (lists + shown + placeholders).filter { it.isNotEmpty() }.toSet()
    }

    private fun checkViews(blocks: List<Block>, hidden: Set<String> = registry.leftOut, entities: List<EntityState> = home) {
        val html = page(blocks)
        val links = values(html, "data-view-link")
        assertEquals("the start is the first view", Examples.START, links.first())
        val views = links.toSet()
        val shown = modules(blocks).flatMap { Cards.viewsOf(it.content) }.toSet()
        assertEquals("every view a module names has a link, and every link leads to a view with modules", views, shown)
        assertTrue(values(html, "data-in").flatMap { it.split(' ') }.all { it in views })
        val popups = values(html, "id").toSet()
        assertTrue(values(html, "popovertarget").all { it in popups })
        val known = entities.filter { it.state != "unavailable" }.map { it.entityId }.toSet() - hidden
        val unknown = named(html) - known
        assertTrue("entities that the home does not have or hides: $unknown", unknown.isEmpty())
    }

    @Test
    fun aHomeWithRoomsGetsAViewForEachOfThemInItsOrder() {
        val blocks = Examples.create(english, catalog, registry, "Our Home")
        val html = page(blocks)
        val rooms = Regex("""<a class="room" href="#([\w-]+)" data-view-link="\1" data-area="([\w-]+)">""").findAll(html).map { it.groupValues[1] to it.groupValues[2] }.toList()
        assertEquals(listOf("living_room" to "living_room", "kitchen" to "kitchen", "bedroom" to "bedroom"), rooms)
        assertEquals(3, Regex("""<span class="picture" style="--tone: var\(--room-[1-6]\)" aria-hidden="true"><img alt="" decoding="async"></span>""").findAll(html).count())
        val names = modules(blocks).map { it.name }
        for (part in listOf("Living Room · Header", "Living Room · Media", "Living Room · Lights", "Living Room · Climate", "Living Room · Devices", "Kitchen · Header", "Bedroom · Lights")) {
            assertTrue(part, part in names)
        }
        assertEquals(listOf("Malu icons", "Back", "Top bar", "Greeting", "Rooms", "Favorites · Header", "Favorites"), names.take(7))
        assertEquals(listOf("More info", "Mini player", "Menu"), names.takeLast(3))
        assertTrue(html.contains("""<span class="name">Ceiling</span>"""))
        assertTrue(html.contains("""<span class="name">Room climate</span>"""))
        checkViews(blocks)
    }

    @Test
    fun whatLiesInNoRoomShowsInMoreAndWhatHomeAssistantHidesNowhere() {
        val blocks = Examples.create(english, catalog, registry, "Our Home")
        val more = modules(blocks).filter { Examples.MORE in Cards.viewsOf(it.content) }.joinToString("\n") { it.content }
        for (id in listOf("weather.home", "person.alex", "calendar.family", "vacuum.robot", "lock.front_door", "sensor.outdoor_temperature", "script.good_night", "camera.front_door")) {
            assertTrue(id, more.contains("\"$id"))
        }
        val html = page(blocks)
        for (id in listOf("light.helper", "sensor.living_room_signal", "switch.broken", "automation.morning")) assertFalse(id, html.contains(id))
        assertTrue(html.contains("scene.bedroom_night"))
    }

    @Test
    fun theGreetingAndTheMiniPlayerNameTheirEntities() {
        val html = page(Examples.create(english, catalog, registry, "Our Home"))
        val heading = Regex("""<h1 class="climate"[^>]*>""").find(html)!!.value
        assertEquals(listOf("sensor.bedroom_temperature sensor.kitchen_temperature sensor.living_room_temperature"), values(heading, "data-temperature").map { it.split(' ').sorted().joinToString(" ") })
        assertEquals(listOf("binary_sensor.kitchen_window binary_sensor.living_room_window"), values(heading, "data-windows").map { it.split(' ').sorted().joinToString(" ") })
        assertEquals(listOf("person.alex person.sam"), values(heading, "data-people"))
        assertEquals(listOf("weather.home"), values(heading, "data-outside"))
        assertEquals(listOf("Our Home"), values(heading, "data-home"))
        assertEquals(listOf("media_player.living_room_speaker media_player.living_room_tv media_player.kitchen_speaker"), values(html, "data-players"))
    }

    @Test
    fun theFirstFavoritesAreAFewOfEachKindAndTheToDoLists() {
        val html = page(Examples.create(english, catalog, registry, "Our Home"))
        assertEquals(
            listOf("light.living_room climate.living_room media_player.living_room_speaker switch.coffee_machine todo.ideas todo.shopping_list"),
            values(html, "data-favorites"),
        )
        val tile = Regex("""<button class="tile life" data-fav="todo.shopping_list"[^>]*>.*?</button>""").find(html)!!.value
        assertTrue(tile, tile.contains("""data-where="To-do list" data-entity="todo.shopping_list" data-info>"""))
        assertTrue(tile, tile.contains("""<use href="#list"/>""") && tile.contains("""<span data-show="todo.shopping_list todo"></span>"""))

        val withoutLists = Catalog(home.filter { it.domain != "todo" }.sortedBy { it.entityId })
        val plain = page(Examples.create(english, withoutLists, registry, "Our Home"))
        assertEquals(
            listOf("light.living_room light.kitchen_ceiling light.bedside_lamp climate.living_room media_player.living_room_speaker switch.coffee_machine"),
            values(plain, "data-favorites"),
        )
        assertFalse(plain.contains("todo."))
    }

    @Test
    fun eachToDoListHasItsPartInMore() {
        val blocks = Examples.create(english, catalog, registry, "Our Home")
        val lists = modules(blocks).filter { it.content.contains("data-todo") }
        assertEquals(listOf("Ideas", "Shopping List"), lists.map { it.name })
        assertEquals(
            "<section data-view=\"more\" data-where=\"To-do list\">\n  <div class=\"section-head\"><h2>Shopping List</h2></div>\n" +
                "  <div class=\"todo\" data-todo=\"todo.shopping_list\" data-most=\"8\"></div>\n</section>",
            lists.last().content,
        )
        checkViews(blocks)
    }

    @Test
    fun theFacesOpenAViewOfThePeople() {
        val blocks = Examples.create(english, catalog, registry, "Our Home")
        val html = page(blocks)
        assertTrue(html.contains("""<a class="people" href="#people" data-view-link="people" aria-label="People">"""))
        val head = modules(blocks).single { it.name == "People · Header" }.content
        assertEquals(
            "<header class=\"greeting\" data-view=\"people\">\n  <p><span data-count=\"person.alex person.sam\" data-none=\"Nobody at home\" " +
                "data-unit=\"at home\"></span></p>\n  <h1>People</h1>\n</header>",
            head,
        )
        val people = modules(blocks).single { it.name == "People" }.content
        assertTrue(people, people.startsWith("""<section data-view="more people">""" + "\n" + """  <div class="section-head" data-in="more"><h2>People</h2></div>"""))
        assertTrue(Examples.PEOPLE in Cards.viewsOf(modules(blocks).single { it.name == "Back" }.content))
        val de = texts("values-de")
        val german = page(Examples.create(de, catalog, registry, "Our Home"))
        assertTrue(german.contains("data-none=\"${de.string(R.string.example_nobody_home)}\" data-unit=\"${de.string(R.string.example_at_home)}\""))
        checkViews(blocks)
    }

    @Test
    fun aHomeWithoutAreasIsOneRoomNamedLikeTheHome() {
        for (rooms in listOf(Rooms.NONE, Rooms(areas = registry.areas))) {
            val blocks = Examples.create(english, catalog, rooms, "Our Home")
            val html = page(blocks)
            assertEquals(listOf("home"), Regex("""<a class="room" href="#([\w-]+)"""").findAll(html).map { it.groupValues[1] }.toList())
            assertTrue(html.contains("""<span class="name">Our Home</span>"""))
            val names = modules(blocks).map { it.name }
            assertTrue(names.toString(), "Our Home · Lights" in names && "Our Home · Media" in names && "Our Home · Climate" in names)
            assertEquals(listOf("More · Header", "Weather", "People", "Calendar"), names.filter { it.startsWith("More · ") || it in listOf("Weather", "People", "Calendar") })
            assertTrue(html.contains("light.kitchen_counter") && html.contains("cover.bedroom_blinds"))
            checkViews(blocks, rooms.leftOut)
        }
    }

    @Test
    fun aHomeWithFewEntitiesStillHasAllItNeeds() {
        val lamp = entity("light.lamp", "off", "friendly_name" to "Lamp", "supported_color_modes" to listOf("brightness"))
        val blocks = Examples.create(english, Catalog(listOf(lamp)), Rooms.NONE, null)
        assertEquals(
            listOf("Malu style · Basics", "Malu style · Parts", "Malu style · Views", "Your style", "Malu script · Core", "Malu script · Views"),
            blocks.filter { it.kind != BlockKind.MODULE }.map { it.name },
        )
        assertEquals(
            listOf("Malu icons", "Back", "Greeting", "Rooms", "Favorites · Header", "Favorites", "Lights · Header", "Home · Header", "Home · Lights", "More info", "Menu"),
            modules(blocks).map { it.name },
        )
        val html = page(blocks)
        assertEquals(listOf("light.lamp"), values(html, "data-favorites"))
        assertEquals(listOf("lights", "favorites"), values(html.substringAfter("class=\"menu-bar\""), "data-view-link"))
        assertTrue(html.contains("class=\"malu-settings\""))
        checkViews(blocks, entities = listOf(lamp))

        val empty = Examples.create(english, Catalog(), Rooms.NONE, "Flat")
        assertEquals(listOf("Malu icons", "Back", "Greeting", "Favorites · Header", "Favorites", "More info", "Menu"), modules(empty).map { it.name })
    }

    @Test
    fun theStyleAndItsScriptNameNoEntityOfTheirOwn() {
        // Only actions and the script's own malu.* storage keys may look like entity IDs.
        val text = MaluStyle.Part.entries.joinToString("\n") { it.content }
        val named = Regex(""""([a-z_]+)\.([a-z0-9_]+)"""").findAll(text).map { it.groupValues }.toList()
        assertTrue(named.isNotEmpty())
        val strays = named.filter { (_, domain, name) -> domain != "malu" && name !in actions }.map { it[0] }
        assertTrue("entities named by the style itself: $strays", strays.isEmpty())
        for (part in MaluStyle.Part.entries) {
            when (part.kind) {
                BlockKind.STYLE -> assertTrue(part.key, part.content.startsWith("/*\n * ${MaluStyle.MARK}"))
                BlockKind.SCRIPT -> assertTrue(part.key, part.content.startsWith("// ${MaluStyle.SCRIPT_MARK}"))
                BlockKind.MODULE -> assertTrue(part.key, MaluStyle.isSprite(part.content))
            }
        }
    }

    @Test
    fun theDashboardBringsTheStyleInPartsAndTheUsersOwnStylesheet() {
        val blocks = Examples.create(english, catalog, registry, "Our Home")
        assertEquals(MaluStyle.blocks(english, music = true).map { it.part }, blocks.filter { it.part != null }.map { it.part })
        assertEquals("the icons come first among the modules", "icons", blocks.first { it.kind == BlockKind.MODULE }.part)
        assertEquals(
            listOf("Malu style · Basics", "Malu style · Parts", "Malu style · Views", "Malu style · Music", "Your style"),
            blocks.filter { it.kind == BlockKind.STYLE }.map { it.name },
        )
        val quiet = Examples.create(english, Catalog(catalog.entities.filter { it.domain != "media_player" }), registry, "Our Home")
        assertEquals("a home without players has no music", MaluStyle.blocks(english).map { it.part }, quiet.filter { it.part != null }.map { it.part })
        assertFalse(page(quiet).contains("class=\"player\""))
    }

    @Test
    fun theMediaViewIsAPlayerForOneSpeakerAtATime() {
        val html = page(Examples.create(english, catalog, registry, "Our Home"))
        // Every player in the order of the rooms, named by its room, and by itself where the room has more than one.
        assertEquals(
            listOf("media_player.living_room_speaker media_player.living_room_tv media_player.kitchen_speaker"),
            values(html, "data-speakers"),
        )
        assertEquals(listOf("media_player.living_room_speaker", "media_player.living_room_tv", "media_player.kitchen_speaker"), values(html, "data-speaker"))
        for (name in listOf("Living Room · Speaker", "Living Room · TV", "Kitchen")) assertTrue(name, html.contains("<span class=\"name\">$name</span>"))
        assertTrue(html.contains("<button class=\"pick\" popovertarget=\"speakers\" data-in=\"media\""))
        // The keys, each for what the speaker can do; the script gives them their speaker.
        for (action in listOf("shuffle_set", "media_previous_track", "media_play_pause", "media_next_track", "repeat_set")) {
            assertTrue(action, html.contains("data-do=\"media_player.$action\""))
        }
        // The rooms keep their players; the media view has no list of rooms and no heading.
        assertFalse(html.contains("<section data-view=\"living_room media\""))
        assertTrue(html.contains("<section data-view=\"living_room\" data-where=\"Living Room\">\n  <div class=\"section-head\"><h2>Media</h2></div>"))
        assertFalse(html.contains("<header class=\"greeting\" data-view=\"media\">"))
        // Without speakers that can play together, there is nothing to group.
        assertFalse(values(html, "data-view").any { Examples.GROUP in it.split(' ') })
        assertFalse(html.contains("data-party"))
        assertEquals(listOf("media"), values(html, "data-rest"))
    }

    @Test
    fun speakersThatCanPlayTogetherGetTheirGroupView() {
        fun grouping(id: String) = setOf("media_player.living_room_speaker", "media_player.kitchen_speaker").contains(id)
        val together = Catalog(home.map { each ->
            if (!grouping(each.entityId)) return@map each
            each.copy(attributes = JsonObject(each.attributes + ("supported_features" to JsonPrimitive(152511 or 524288 or 2048))))
        }.sortedBy { it.entityId })
        val html = page(Examples.create(english, together, registry, "Our Home"))
        val top = values(html, "data-view").first { it.startsWith("favorites") }.split(' ')
        assertEquals("the group view comes right after the media view", top.indexOf(Examples.MEDIA) + 1, top.indexOf(Examples.GROUP))
        assertTrue(html.contains("<a class=\"round key\" href=\"#group\" data-view-link=\"group\" data-in=\"media\""))
        assertTrue("the rooms open as a small menu from a pill", html.contains("<button class=\"pill along\" popovertarget=\"rooms\""))
        assertTrue(html.contains("<div class=\"popup along\" id=\"rooms\" popover><div data-rooms></div><a class=\"option volumes\" href=\"#group\" data-view-link=\"group\" hidden>"))
        assertTrue(html.contains("<div class=\"grid\" data-joins></div>"))
        assertTrue(html.contains("<div class=\"balance\" data-balance>"))
        assertTrue("a speaker that chooses its source gets the sources", html.contains("<button class=\"pill source\" popovertarget=\"sources\""))
        assertTrue(html.contains("<div class=\"popup sources\" id=\"sources\" popover><div data-inputs></div></div>"))
        assertTrue("the choice of speaker opens under its name", html.contains("<div class=\"popup speakers\" id=\"speakers\" popover>"))
        assertEquals(listOf("media group"), values(html, "data-rest"))
    }

    @Test
    fun theCardPickerMakesCardsOfTheSameStyle() {
        val light = home.first { it.entityId == "light.floor_lamp" }
        assertTrue(Cards.card(light, english).contains("""<button class="tile wide lamp" data-entity="light.floor_lamp" data-action="light.toggle" data-drag="light">"""))
        val switch = home.first { it.entityId == "switch.coffee_machine" }
        assertTrue(Cards.card(switch, english).contains("""data-action="switch.toggle""""))
        val thermostat = home.first { it.entityId == "climate.living_room" }
        assertTrue(Cards.card(thermostat, english).contains("""data-entity="climate.living_room" data-info>"""))
        val player = home.first { it.entityId == "media_player.kitchen_speaker" }
        assertTrue(Cards.card(player, english).contains("""data-drag="volume" role="slider" aria-label="Volume" data-info>"""))
        val scene = home.first { it.entityId == "scene.living_room_evening" }
        assertTrue(Cards.card(scene, english).startsWith("""<div class="scenes" data-scenes>"""))
        val camera = home.first { it.entityId == "camera.front_door" }
        assertTrue(Cards.card(camera, english).contains("""<img data-camera="camera.front_door" alt="">"""))
        assertEquals("""<div class="section-head"><h2>A &amp; B</h2></div>""", Cards.sectionTitle("A & B"))
        val inRoom = Cards.inViews(Cards.card(switch, english), Cards.viewsOf("""<!-- part --><section data-view="kitchen lights" data-where="Kitchen">"""))
        assertEquals(listOf("kitchen", "lights"), Cards.viewsOf(inRoom))
    }

    @Test
    fun aNameFromTheHomeNeverBecomesAPlaceholder() {
        val placeholder = Regex("""\{\u0000*\{""")
        for (name in listOf("{{ lock.door }}", "{\u0000{ lock.door }}")) {
            val things = listOf(
                entity("switch.kettle", "off", "friendly_name" to name),
                entity("scene.evening", "unknown", "friendly_name" to name),
                entity("camera.porch", "idle", "friendly_name" to name),
                entity("person.ada", "home", "friendly_name" to name),
                entity("calendar.home", "off", "friendly_name" to name),
                entity("todo.list", "1", "friendly_name" to name, "supported_features" to 15),
                entity("lock.door", "locked", "friendly_name" to "Door"),
            )
            val rooms = Rooms(listOf(Area("porch", name, null, null)), things.take(3).associate { it.entityId to "porch" })
            val html = page(Examples.create(english, Catalog(things.sortedBy { it.entityId }), rooms, name))
            assertFalse(html, placeholder.containsMatchIn(html))
            val shown = name.replace("\u0000", "\uFFFD")
            assertTrue("the name still reads as it is", html.replace("\u200B", "").contains("<span class=\"name\">$shown</span>"))
            for (thing in things) {
                val card = Cards.card(thing, english)
                assertFalse(card, placeholder.containsMatchIn(card))
            }
        }
    }

    @Test
    fun aHeadingThePersonTypesKeepsItsPlaceholder() {
        // The heading is the person's own text, as a module of theirs is: a placeholder in it shows the entity.
        assertEquals(
            """<div class="section-head"><h2>Outside {{ sensor.outside_temperature }}</h2></div>""",
            Cards.sectionTitle("Outside {{ sensor.outside_temperature }}"),
        )
        assertEquals("""<div class="section-head"><h2>&lt;b>Outside</h2></div>""", Cards.sectionTitle("<b>Outside"))
    }

    @Test
    fun theCatalogAsThePhoneStoresItMakesTheSameDashboard() {
        // Without a connection after a restart, the examples come from the stored catalog.
        fun made(known: Catalog) = Examples.create(english, known, registry, "Our Home").map { Triple(it.kind, it.name, it.content) }
        assertEquals(made(catalog), made(Catalog(catalog.entities.map { it.forCatalog() })))
    }

    @Test
    fun aPersonHomeAssistantHasNoStateForStaysOutAlsoOfflineFromTheStoredCatalog() {
        // Such as a former housemate: the live catalog leaves them out, and so does the one the phone stores.
        val former = entity("person.former", "unavailable", "friendly_name" to "Former")
        val known = Catalog((home.filter { it.domain != "person" } + former).sortedBy { it.entityId })
        fun made(known: Catalog) = page(Examples.create(english, known, registry, "Our Home"))
        val stored = made(known.forStorage())
        assertFalse(stored.contains("person.former"))
        assertFalse(values(stored, "data-view").any { Examples.PEOPLE in it.split(' ') })
        assertEquals(made(known), stored)
    }

    @Test
    fun aNameLeavesOutThePlaceItStandsIn() {
        assertEquals("Ceiling", Examples.shortName("Kitchen Ceiling", "Kitchen"))
        assertEquals("Lamp", Examples.shortName("Lamp café", "Café"))
        assertEquals("Kitchenette", Examples.shortName("Kitchenette", "Kitchen"))
        assertEquals("Kitchen", Examples.shortName("Kitchen", "Kitchen"))
        assertEquals("Lights", Examples.shortName("Living room lights", "Living Room"))
    }
}
