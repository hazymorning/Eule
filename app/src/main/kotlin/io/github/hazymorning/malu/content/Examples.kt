package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.Cards.OPENINGS
import io.github.hazymorning.malu.content.Cards.choosesSource
import io.github.hazymorning.malu.content.Cards.deviceClass
import io.github.hazymorning.malu.content.Cards.escape
import io.github.hazymorning.malu.content.Cards.groups
import io.github.hazymorning.malu.content.Cards.hasVolume
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.ha.Area
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.Rooms

/**
 * The first dashboard, in the Malu style, made from the user's own home. The rooms are the home's areas in Home
 * Assistant's order; a home without any is one room.
 */
object Examples {
    fun create(texts: Cards.Texts, catalog: Catalog, rooms: Rooms, home: String?): List<Block> {
        val words = Words(texts)
        val plan = Plan(catalog, rooms, home?.takeIf { it.isNotBlank() } ?: texts.string(R.string.example_home))
        val modules = start(plan, words) + favorites(plan, words) + heads(plan, words) + music(plan, words) +
            plan.rooms.flatMap { room(it, words) } + more(plan, words) + fixed(plan, words)
        // The style's stylesheets, the user's own and its scripts, then the icons first among the modules. The music
        // parts come only with players.
        return MaluStyle.blocks(texts, music = plan.hasMedia) + modules.map { Block(kind = BlockKind.MODULE, name = it.name, content = it.content) }
    }

    private class Module(val name: String, val content: String)

    private class Plan(catalog: Catalog, registry: Rooms, val home: String) {
        private val known = catalog.entities.filter { it.entityId !in registry.leftOut }
        val shown = known.filter(::usable).ifEmpty { known }
        private val views = mutableSetOf(START, FAVORITES, LIGHTS, MEDIA, GROUP, MORE, PEOPLE, INFO)

        // Each area with something to show is a room, else the whole home is one.
        private val inAreas = registry.areas.mapNotNull { area ->
            val contents = Contents(shown.filter { registry.areaOf[it.entityId] == area.id }, area.name, automations = true)
            if (contents.empty) null else Room(claim(slug(area.id)), area.name, area, contents)
        }
        val rooms = inAreas.ifEmpty {
            val contents = Contents(shown, home, automations = false)
            if (contents.empty) emptyList() else listOf(Room(claim(HOME), home, null, contents))
        }

        // What lies in no area, where the home has rooms; only so much of each kind, so that it stays calm.
        val elsewhere = Contents(
            if (inAreas.isEmpty()) emptyList() else shown.filter { it.entityId !in registry.areaOf },
            place = "",
            automations = false,
            most = MOST_ELSEWHERE,
        )
        val weather = shown.filter { it.domain == "weather" }
        val people = shown.filter { it.domain == "person" }
        val calendars = shown.filter { it.domain == "calendar" }.take(MOST_ELSEWHERE)
        val todos = shown.filter { it.domain == "todo" }.sortedBy { it.friendlyName.lowercase() }.take(MOST_ELSEWHERE)

        val lights = rooms.flatMap { it.contents.lights }
        val players = rooms.flatMap { it.contents.media }
        val hasLights = rooms.any { it.contents.lights.isNotEmpty() || it.contents.scenes.isNotEmpty() }
        val hasMedia = players.isNotEmpty()
        val hasMore = weather.isNotEmpty() || people.isNotEmpty() || calendars.isNotEmpty() || todos.isNotEmpty() || !elsewhere.empty

        /**
         * Every player the music view can show, in the order of the rooms, with the name its choice gives it: the room's
         * name where the room has one player, else the room's name and the player's.
         */
        val speakers: List<Pair<EntityState, String>> = rooms.flatMap { room ->
            val media = room.contents.media
            media.map { it to if (room.area == null) room.contents.name(it) else if (media.size == 1) room.name else "${room.name} · ${room.contents.name(it)}" }
        } + elsewhere.media.map { it to it.friendlyName }

        /** Whether two players or more can play together, so that the music view groups them. */
        val grouping = hasMedia && speakers.count { it.first.groups() } >= 2

        /** Every view but the start, in the order the page has them. */
        val subviews = listOfNotNull(FAVORITES, LIGHTS.takeIf { hasLights }, MEDIA.takeIf { hasMedia }, GROUP.takeIf { grouping }) +
            rooms.map { it.view } + listOfNotNull(MORE.takeIf { hasMore }, PEOPLE.takeIf { people.isNotEmpty() }, INFO)

        private fun claim(wanted: String): String {
            var name = wanted
            var next = 2
            while (!views.add(name)) name = "$wanted-${next++}"
            return name
        }
    }

    private fun start(plan: Plan, words: Words): List<Module> {
        val modules = mutableListOf<Module>()
        // In the music view also the speaker it shows, to choose another, and the key to group speakers.
        val pick = if (plan.hasMedia && plan.speakers.size > 1) {
            "  <button class=\"pick\" popovertarget=\"$SPEAKERS\" data-in=\"$MEDIA\" aria-label=\"${escape(words.chooseSpeaker)}\">" +
                "${icon("speaker")}<span class=\"name\" data-picked></span>${icon("down", "chevron")}</button>\n"
        } else {
            ""
        }
        val group = if (plan.grouping) {
            "  <a class=\"round key\" href=\"#$GROUP\" data-view-link=\"$GROUP\" data-in=\"$MEDIA\" aria-label=\"${escape(words.groupSpeakers)}\">" +
                "${icon("link")}<span class=\"badge\" data-together></span></a>\n"
        } else {
            ""
        }
        // The page's first link names its start view.
        modules += Module(
            words.back,
            "<div class=\"top\" data-view=\"${plan.subviews.joinToString(" ")}\">\n" +
                "  <a class=\"round key\" href=\"#\" data-view-link=\"$START\" data-back aria-label=\"${escape(words.back)}\">${icon("back")}</a>\n" +
                pick +
                "  <button class=\"round key\" popovertarget=\"$SHEET\" data-in=\"$FAVORITES\" " +
                "aria-label=\"${escape(words.editFavorites)}\">${icon("tune")}</button>\n" +
                group +
                "</div>",
        )
        if (plan.hasMore) {
            val faces = if (plan.people.isEmpty()) "" else "\n" + faces(plan.people, words)
            modules += Module(
                words.top,
                "<div class=\"top\" data-view=\"$START\">\n" +
                    "  <a class=\"round key\" href=\"#$MORE\" data-view-link=\"$MORE\" aria-label=\"${escape(words.more)}\">${icon("menu")}</a>" +
                    "$faces\n</div>",
            )
        }
        modules += Module(words.greeting, greeting(plan, words))
        if (plan.rooms.isNotEmpty()) {
            val cards = plan.rooms.joinToString("\n") { roomCard(it) }
            modules += Module(words.rooms, "<nav class=\"rooms\" data-view=\"$START\" aria-label=\"${escape(words.rooms)}\">\n$cards\n</nav>")
        }
        return modules
    }

    /** Every device and every to-do list can be a favorite; [defaults] are the first ones. */
    private fun favorites(plan: Plan, words: Words): List<Module> {
        val pool = plan.rooms.flatMap { room -> room.contents.favorites().map { Favorite(it, room.name, room.contents.sensors) } } +
            plan.elsewhere.favorites().map { Favorite(it, plan.elsewhere.partOf(it, words)) } + plan.todos.map { Favorite(it, words.todoList) }
        val tiles = pool.joinToString("") { "    ${Cards.tile(it.entity, it.entity.friendlyName, where = it.where, info = it.info)}\n" }
        val chosen = defaults(plan.rooms.map { it.contents } + plan.elsewhere, plan.todos).filter { id -> pool.any { it.entity.entityId == id } }
        return listOf(
            Module("${words.favorites} · ${words.header}", head(FAVORITES, "<p data-fav-count></p>", words.favorites)),
            Module(
                words.favorites,
                "<section data-view=\"$START $FAVORITES\">\n" +
                    "  <div class=\"section-head\" data-in=\"$START\"><h2>${escape(words.favorites)}</h2>" +
                    "<button popovertarget=\"$SHEET\">${escape(words.edit)}</button></div>\n" +
                    "  <div class=\"grid\" data-favorites=\"${chosen.joinToString(" ")}\">\n$tiles  </div>\n" +
                    "  <div class=\"sheet\" id=\"$SHEET\" popover>\n" +
                    "    <div class=\"section-head\"><h2>${escape(words.editFavorites)}</h2><button class=\"round key\" " +
                    "popovertarget=\"$SHEET\" popovertargetaction=\"hide\" aria-label=\"${escape(words.close)}\">${icon("close")}</button></div>\n" +
                    "    <p class=\"hint\">${escape(words.favoritesHint)}</p>\n" +
                    "    <div class=\"search\">${icon("search")}<input type=\"search\" placeholder=\"${escape(words.search)}\" " +
                    "aria-label=\"${escape(words.searchDevices)}\" autocomplete=\"off\" autocapitalize=\"off\" spellcheck=\"false\" " +
                    "enterkeyhint=\"search\"><button class=\"clear\" type=\"button\" aria-label=\"${escape(words.clearSearch)}\" " +
                    "hidden>${icon("close")}</button></div>\n" +
                    "    <div class=\"grid\"></div>\n" +
                    "    <p class=\"hint found\" hidden>${escape(words.nothingFound)}</p>\n" +
                    "  </div>\n" +
                    "</section>",
            ),
        )
    }

    /** A thermostat's more-info view also shows the sensors of its room. */
    private class Favorite(val entity: EntityState, val where: String, sensors: List<String> = emptyList()) {
        val info = if (entity.domain == "climate") sensors else emptyList()
    }

    private fun heads(plan: Plan, words: Words) = listOfNotNull(
        Module("${words.lights} · ${words.header}", head(LIGHTS, "<p>${count(plan.lights, words.allLightsOff)}</p>", words.lights))
            .takeIf { plan.hasLights },
    )

    /**
     * The music view: a player for one speaker at a time, with the choice of speaker, the group it plays in and its
     * sources; where speakers can play together, also the view that groups them. The script of the music part fills it in
     * from the players, and only with what a player can do.
     */
    private fun music(plan: Plan, words: Words): List<Module> {
        if (!plan.hasMedia) return emptyList()
        val modules = mutableListOf(Module("${words.media} · ${words.player}", player(plan, words)))
        if (plan.grouping) {
            modules += Module(
                "${words.media} · ${words.group}",
                "<section class=\"together\" data-view=\"$MEDIA\">\n" +
                    "  <div class=\"section-head\"><h2>${escape(words.group)}</h2><a href=\"#$GROUP\" data-together-link>${escape(words.chooseRooms)}</a></div>\n" +
                    "  <div class=\"grid\">\n" +
                    "    <button class=\"tile media wide\" data-party>${icon("link")}<span class=\"text\"><span class=\"name\">${escape(words.party)}</span>" +
                    "<span class=\"status\">${escape(words.partyHint)}</span></span></button>\n" +
                    "    <div class=\"tile media wide on\" data-group hidden><a class=\"press\" href=\"#$GROUP\">${icon("link")}<span class=\"text\">" +
                    "<span class=\"name\"></span><span class=\"status\"></span></span></a><span class=\"keys\"><button class=\"round key\" data-dissolve " +
                    "aria-label=\"${escape(words.dissolve)}\">${icon("unlink")}</button></span></div>\n" +
                    "  </div>\n" +
                    "</section>",
            )
        }
        if (plan.grouping) {
            modules += Module("${words.groupSpeakers} · ${words.header}", head(GROUP, "<p data-together-line></p>", words.groupSpeakers))
            modules += Module(
                "${words.groupSpeakers} · ${words.together}",
                "<section data-view=\"$GROUP\">\n" +
                    "  <div class=\"section-head\"><h2 data-together-title>${escape(words.together)}</h2></div>\n" +
                    "  <div class=\"grid\" data-joins></div>\n" +
                    "</section>",
            )
            modules += Module(
                "${words.groupSpeakers} · ${words.volume}",
                "<section data-view=\"$GROUP\">\n" +
                    "  <div class=\"section-head\"><h2>${escape(words.volume)}</h2></div>\n" +
                    "  <div class=\"balance\" data-balance><div class=\"grid\"></div></div>\n" +
                    "</section>",
            )
        }
        return modules
    }

    /** The player: the cover, what plays, the keys, the volume and, with more than one speaker, the choice of speaker. */
    private fun player(plan: Plan, words: Words): String {
        // A speaker that chooses its source gets a key beside mute that opens its sources as a small menu above it.
        val choosing = plan.speakers.any { it.first.choosesSource() }
        val sourceKey = if (choosing) {
            "<button class=\"round key source\" popovertarget=\"$SOURCES\" aria-label=\"${escape(words.source)}\" hidden>${icon("source")}</button>"
        } else {
            ""
        }
        val sources = if (choosing) "  <div class=\"sources\" id=\"$SOURCES\" popover><div data-inputs></div></div>\n" else ""
        fun key(classes: String, action: String, label: String, inner: String, pressed: Boolean = false) =
            "<button class=\"$classes\" data-do=\"$action\" aria-label=\"${escape(label)}\"" + (if (pressed) " aria-pressed=\"false\"" else "") + ">$inner</button>"
        val choice = if (plan.speakers.size < 2) {
            ""
        } else {
            val rows = plan.speakers.joinToString("\n") { (speaker, name) ->
                "      <button class=\"tile media\" data-speaker=\"${speaker.entityId}\"><span class=\"art\" aria-hidden=\"true\"><img alt=\"\"></span>" +
                    "${icon(if (speaker.deviceClass() == "tv") "tv" else "speaker")}<span class=\"text\"><span class=\"name\">${escape(name)}</span>" +
                    "<span class=\"status\"></span></span>${icon("check", "check")}</button>"
            }
            "  <div class=\"sheet\" id=\"$SPEAKERS\" popover>\n" +
                "    <div class=\"section-head\"><h2>${escape(words.speakers)}</h2><button class=\"round key\" popovertarget=\"$SPEAKERS\" " +
                "popovertargetaction=\"hide\" aria-label=\"${escape(words.close)}\">${icon("close")}</button></div>\n" +
                "    <div class=\"grid pick-list\">\n$rows\n    </div>\n" +
                "  </div>\n"
        }
        return "<section class=\"player\" data-view=\"$MEDIA\" data-speakers=\"${plan.speakers.joinToString(" ") { it.first.entityId }}\">\n" +
            "  <span class=\"art\" aria-hidden=\"true\">${icon("music")}<img alt=\"\"><img alt=\"\"></span>\n" +
            "  <div class=\"about\"><div class=\"words\"><h2 class=\"title\">${escape(words.nothingPlaying)}</h2><p class=\"artist\"></p></div></div>\n" +
            "  <div class=\"transport\">\n" +
            "    ${key("round shuffle", "media_player.shuffle_set", words.shuffle, icon("shuffle"), pressed = true)}\n" +
            "    ${key("round", "media_player.media_previous_track", words.previous, icon("prev"))}\n" +
            "    ${key("round main", "media_player.media_play_pause", words.play, RING + icon("play", "when-paused") + icon("pause", "when-playing") + icon("power", "when-off"))}\n" +
            "    ${key("round", "media_player.media_next_track", words.next, icon("next"))}\n" +
            "    ${key("round repeat", "media_player.repeat_set", words.repeat, icon("repeat"), pressed = true)}\n" +
            "  </div>\n" +
            "  <div class=\"tile meter media wide level\" data-drag=\"volume\" role=\"slider\" aria-label=\"${escape(words.volume)}\">" +
            "<span class=\"fill\" style=\"--max: 1\"></span>${icon("volume")}<span class=\"text\"><span class=\"name\">${escape(words.volume)}</span>" +
            "<span class=\"status\"></span></span><span class=\"keys\">$sourceKey<button class=\"round key mute\" aria-label=\"${escape(words.mute)}\" " +
            "aria-pressed=\"false\">${icon("mute")}</button></span></div>\n" +
            sources +
            choice +
            "</section>"
    }

    /** A room's view; its lights also show in the view of all lights. */
    private fun room(room: Room, words: Words): List<Module> {
        val contents = room.contents
        val status = room.status()
        val modules = mutableListOf(
            Module("${room.name} · ${words.header}", head(room.view, if (status.isEmpty()) "" else "<p>${status.joinToString(" · ")}</p>", room.name)),
        )
        fun part(title: String, also: String?, body: List<String>) {
            val views = listOfNotNull(room.view, also)
            val heading = if (also == null) escape(title) else titles(also to room.name, room.view to title)
            modules += Module("${room.name} · $title", section(views, heading, body, room.name))
        }
        if (contents.media.isNotEmpty()) part(words.media, null, contents.mediaParts(words))
        if (contents.lights.isNotEmpty() || contents.scenes.isNotEmpty()) {
            part(if (contents.lights.isEmpty()) words.scenes else words.lights, LIGHTS, contents.lightParts(words))
        }
        val climate = contents.climateTiles(words, together = true)
        if (climate.isNotEmpty()) part(words.climate, null, listOf(Cards.grid(climate)))
        if (contents.devices.isNotEmpty()) part(words.devices, null, listOf(Cards.grid(contents.devices.map { contents.tile(it) })))
        if (contents.cameras.isNotEmpty()) part(words.cameras, null, contents.cameras.map { Cards.camera(it, contents.name(it)) })
        return modules
    }

    /** The view with more, such as the weather, the to-do lists and what lies in no area, and the people's view. */
    private fun more(plan: Plan, words: Words): List<Module> {
        if (!plan.hasMore) return emptyList()
        val weather = plan.weather.firstOrNull()?.let { "<p><span data-show=\"${it.entityId} weather\"></span></p>" }.orEmpty()
        val modules = mutableListOf(Module("${words.more} · ${words.header}", head(MORE, weather, words.more)))
        if (plan.people.isNotEmpty()) {
            val home = "<p>${count(plan.people, words.nobodyHome, words.atHome)}</p>"
            modules += Module("${words.people} · ${words.header}", head(PEOPLE, home, words.people))
        }
        fun part(name: String, title: String, body: List<String>, views: List<String> = listOf(MORE), where: String? = null, headIn: String? = null) {
            modules += Module(name, section(views, escape(title), body, where, headIn))
        }
        if (plan.weather.isNotEmpty()) {
            val forecast = "<h3>${escape(words.nextDays)}</h3>\n<div class=\"days\" data-forecast=\"${plan.weather.first().entityId}\"></div>"
            part(words.weather, words.weather, listOf(Cards.grid(plan.weather.map { Cards.tile(it, it.friendlyName, wide = true) }), forecast))
        }
        if (plan.people.isNotEmpty()) {
            val tiles = Cards.grid(plan.people.map { Cards.tile(it, it.friendlyName) })
            part(words.people, words.people, listOf(tiles), listOf(MORE, PEOPLE), headIn = MORE)
        }
        if (plan.calendars.isNotEmpty()) {
            part(words.calendar, words.calendar, listOf(Cards.grid(plan.calendars.map { Cards.tile(it, it.friendlyName, wide = true) })))
        }
        for (list in plan.todos) part(list.friendlyName, list.friendlyName, listOf(Cards.todo(list)), where = words.todoList)
        val rest = plan.elsewhere
        if (rest.media.isNotEmpty()) part("${words.more} · ${words.media}", words.media, rest.mediaParts(words))
        if (rest.lights.isNotEmpty() || rest.scenes.isNotEmpty()) {
            val title = if (rest.lights.isEmpty()) words.scenes else words.lights
            part("${words.more} · $title", title, rest.lightParts(words))
        }
        val climate = rest.climateTiles(words, together = false)
        if (climate.isNotEmpty()) part("${words.more} · ${words.climate}", words.climate, listOf(Cards.grid(climate)))
        if (rest.devices.isNotEmpty()) part("${words.more} · ${words.devices}", words.devices, listOf(Cards.grid(rest.devices.map { rest.tile(it) })))
        if (rest.cameras.isNotEmpty()) part("${words.more} · ${words.cameras}", words.cameras, rest.cameras.map { Cards.camera(it, it.friendlyName) })
        return modules
    }

    /** The more-info view, the mini player and the menu bar. */
    private fun fixed(plan: Plan, words: Words): List<Module> {
        fun key(view: String, tint: String, title: String, icon: String, counted: List<EntityState>) =
            "<a class=\"$tint\" href=\"#$view\" data-view-link=\"$view\" aria-label=\"${escape(title)}\">${icon(icon)}" +
                "<span class=\"badge\" data-count=\"${ids(counted)}\"></span></a>"
        val keys = listOfNotNull(
            key(MEDIA, "media", words.media, "music", plan.players).takeIf { plan.hasMedia },
            key(LIGHTS, "lamp", words.lights, "bulb", plan.lights).takeIf { plan.hasLights },
            "<a href=\"#$FAVORITES\" data-view-link=\"$FAVORITES\" aria-label=\"${escape(words.favorites)}\">${icon("star")}</a>",
            "<button class=\"malu-settings\" aria-label=\"${escape(words.settings)}\">${icon("gear")}</button>",
        )
        return listOfNotNull(
            Module(
                words.moreInfo,
                "<section class=\"info\" data-view=\"$INFO\">\n" +
                    "  <a href=\"#$INFO\" data-view-link=\"$INFO\" hidden tabindex=\"-1\" aria-hidden=\"true\"></a>\n" +
                    "  <header class=\"greeting\"><p class=\"info-where\"></p><h1 class=\"info-name\"></h1></header>\n" +
                    "  <div class=\"info-body\"></div>\n" +
                    "</section>",
            ),
            Module(
                words.miniPlayer,
                "<aside class=\"mini\" aria-label=\"${escape(words.playback)}\" data-players=\"${ids(plan.players)}\" data-open=\"#$MEDIA\" " +
                    "data-rest=\"${listOfNotNull(MEDIA, GROUP.takeIf { plan.grouping }).joinToString(" ")}\" hidden>\n" +
                    "  <div class=\"mini-track\"></div>\n" +
                    "  <div class=\"mini-dots\" hidden></div>\n" +
                    "</aside>",
            ).takeIf { plan.hasMedia },
            Module(words.menu, keys.joinToString("\n", "<nav class=\"menu-bar\" aria-label=\"${escape(words.mainMenu)}\">\n", "\n</nav>") { "  $it" }),
        )
    }

    private class Words(texts: Cards.Texts) {
        val back = texts.string(R.string.example_back)
        val top = texts.string(R.string.example_top)
        val greeting = texts.string(R.string.example_greeting)
        val rooms = texts.string(R.string.example_rooms)
        val header = texts.string(R.string.example_header)
        val favorites = texts.string(R.string.example_favorites)
        val lights = texts.string(R.string.example_lights)
        val media = texts.string(R.string.example_media)
        val climate = texts.string(R.string.example_climate)
        val devices = texts.string(R.string.example_devices)
        val cameras = texts.string(R.string.example_cameras)
        val scenes = texts.string(R.string.example_scenes)
        val more = texts.string(R.string.example_more)
        val weather = texts.string(R.string.example_weather)
        val people = texts.string(R.string.example_people)
        val calendar = texts.string(R.string.example_calendar)
        val moreInfo = texts.string(R.string.example_more_info)
        val miniPlayer = texts.string(R.string.example_mini_player)
        val menu = texts.string(R.string.example_menu)
        val mainMenu = texts.string(R.string.example_main_menu)
        val settings = texts.string(R.string.example_settings)
        val playback = texts.string(R.string.example_playback)
        val roomClimate = texts.string(R.string.example_room_climate)
        val volume = texts.volume
        val edit = texts.string(R.string.example_edit)
        val editFavorites = texts.string(R.string.example_edit_favorites)
        val favoritesHint = texts.string(R.string.example_favorites_hint)
        val search = texts.string(R.string.example_search)
        val searchDevices = texts.string(R.string.example_search_devices)
        val clearSearch = texts.string(R.string.example_clear_search)
        val nothingFound = texts.string(R.string.example_nothing_found)
        val close = texts.string(R.string.example_popup_close)
        val allLightsOff = texts.string(R.string.example_all_lights_off)
        val nothingPlaying = texts.string(R.string.example_nothing_playing)
        val noReadingsFirst = texts.string(R.string.example_no_readings_first)
        val noReadingsSecond = texts.string(R.string.example_no_readings_second)
        val nextDays = texts.string(R.string.example_next_days)
        val atHome = texts.string(R.string.example_at_home)
        val nobodyHome = texts.string(R.string.example_nobody_home)
        val todoList = texts.string(R.string.example_todo_list)
        val player = texts.string(R.string.example_player)
        val group = texts.string(R.string.example_group)
        val source = texts.string(R.string.example_source)
        val groupSpeakers = texts.string(R.string.example_group_speakers)
        val together = texts.string(R.string.example_together)
        val speakers = texts.string(R.string.example_speakers)
        val chooseSpeaker = texts.string(R.string.example_choose_speaker)
        val chooseRooms = texts.string(R.string.example_choose_rooms)
        val party = texts.string(R.string.example_party)
        val partyHint = texts.string(R.string.example_party_hint)
        val dissolve = texts.string(R.string.example_dissolve)
        val shuffle = texts.string(R.string.example_shuffle)
        val previous = texts.string(R.string.example_previous)
        val play = texts.string(R.string.example_play)
        val next = texts.string(R.string.example_next)
        val repeat = texts.string(R.string.example_repeat)
        val mute = texts.string(R.string.example_mute)
    }

    /** An area of the home, or the whole home where it has none. */
    private class Room(val view: String, val name: String, val area: Area?, val contents: Contents) {
        fun status(humidity: Boolean = true): List<String> = listOfNotNull(
            contents.reading("temperature", area?.temperature, "current_temperature", "temp"),
            contents.reading("humidity", area?.humidity, "current_humidity", "pct").takeIf { humidity },
            contents.counted.takeIf { it.isNotEmpty() }?.let { "<span data-count=\"${ids(it)}\"></span>" },
        )
    }

    /** What a room, or the rest of the home, shows: at most [most] of each kind, named without the place's own name. */
    private class Contents(
        private val entities: List<EntityState>,
        val place: String,
        automations: Boolean,
        private val most: Int = Int.MAX_VALUE,
    ) {
        private fun named(list: List<EntityState>) = list.sortedBy { name(it).lowercase() }.take(most)
        private fun of(domain: String) = named(entities.filter { it.domain == domain })

        val media = of("media_player")
        // Groups of lights first, as they switch the others along.
        val lights = entities.filter { it.domain == "light" }
            .sortedWith(compareBy<EntityState> { it.attributes["entity_id"] == null }.thenBy { name(it).lowercase() })
            .take(most)
        val scenes = of("scene")
        val climates = of("climate")
        val temperatures = named(entities.filter { it.reads("temperature") })
        val humidities = named(entities.filter { it.reads("humidity") })
        val openings = named(entities.filter { it.domain == "binary_sensor" && it.deviceClass() in OPENINGS })
        val devices = (DEVICES + listOfNotNull("automation".takeIf { automations })).flatMap(::of)
        val cameras = of("camera")
        val empty = listOf(media, lights, scenes, climates, temperatures, humidities, openings, devices, cameras).all { it.isEmpty() }

        val counted = lights + media + devices.filter { it.domain in COUNTED }

        /** Shown in the more-info view of the room's thermostats */
        val sensors = listOfNotNull(temperatures.firstOrNull(), humidities.firstOrNull()).map { it.entityId }

        fun name(entity: EntityState) = shortName(entity.friendlyName, place)

        fun tile(entity: EntityState) = Cards.tile(entity, name(entity), info = if (entity.domain == "climate") sensors else emptyList())

        /** The place a favorite from the rest of the home names: the part it shows in. */
        fun partOf(entity: EntityState, words: Words) = when (entity.domain) {
            "light" -> words.lights
            "media_player" -> words.media
            "climate" -> words.climate
            else -> words.devices
        }

        fun favorites() = lights + media + climates + devices

        fun mediaParts(words: Words) = listOf(
            Cards.grid(media.flatMap { player -> listOfNotNull(tile(player), Cards.volume(player, words.volume).takeIf { player.hasVolume() }) }),
        )

        fun lightParts(words: Words): List<String> {
            val row = if (scenes.isEmpty()) null else Cards.scenes(scenes.map { it to name(it) })
            return when {
                lights.isEmpty() -> listOfNotNull(row)
                row == null -> listOf(Cards.grid(lights.map { tile(it) }))
                else -> listOf(Cards.grid(lights.map { tile(it) }), "<h3>${escape(words.scenes)}</h3>", row)
            }
        }

        /** With [together], a room's single temperature and humidity sensors share one tile. */
        fun climateTiles(words: Words, together: Boolean): List<String> {
            val sensors = temperatures + humidities
            val readings = if (together && temperatures.size <= 1 && humidities.size <= 1 && sensors.isNotEmpty()) {
                listOf(Cards.readings(sensors, words.roomClimate))
            } else {
                sensors.map { tile(it) }
            }
            return climates.map { tile(it) } + readings + openings.map { tile(it) }
        }

        /** The live value of a reading: the sensor the area names, else the first, else a thermostat's own. */
        fun reading(kind: String, chosen: String?, attribute: String, format: String): String? {
            val sensors = if (kind == "temperature") temperatures else humidities
            val sensor = sensors.firstOrNull { it.entityId == chosen } ?: sensors.firstOrNull()
            if (sensor != null) return "<span data-show=\"${sensor.entityId} $format\"></span>"
            val climate = climates.firstOrNull { it.attributes[attribute] != null } ?: return null
            return "<span data-show=\"${climate.entityId}:$attribute $format\"></span>"
        }
    }

    private fun usable(entity: EntityState) = entity.state != "unavailable" && (entity.state != "unknown" || entity.domain == "scene")

    private fun EntityState.reads(kind: String) = domain == "sensor" && deviceClass() == kind && state.toDoubleOrNull() != null

    /** The first thermostat, a player, a switch and two to-do lists, and lights from different rooms for the rest. */
    private fun defaults(places: List<Contents>, todos: List<EntityState>): List<String> {
        val players = places.flatMap { it.media }
        val devices = places.flatMap { it.devices }
        val others = listOfNotNull(
            places.flatMap { it.climates }.firstOrNull(),
            players.firstOrNull { it.state == "playing" } ?: players.firstOrNull(),
            devices.firstOrNull { it.domain == "switch" } ?: devices.firstOrNull { it.domain == "input_boolean" },
        ) + todos.take(START_TODOS)
        val lights = interleave(places.map { it.lights }).take(START_FAVORITES - others.size)
        return (lights + others).map { it.entityId }
    }

    private fun <T> interleave(lists: List<List<T>>): List<T> {
        val result = mutableListOf<T>()
        var index = 0
        while (lists.any { it.size > index }) {
            lists.forEach { if (it.size > index) result += it[index] }
            index++
        }
        return result
    }

    private fun greeting(plan: Plan, words: Words): String {
        val inRooms = plan.rooms.map { it.contents }
        val sensors = listOf(
            "data-temperature" to ids(inRooms.flatMap { it.temperatures }),
            "data-humidity" to ids(inRooms.flatMap { it.humidities }),
            "data-windows" to ids(inRooms.flatMap { contents -> contents.openings.filter { it.deviceClass() == "window" } }),
            "data-vacuums" to ids(plan.shown.filter { it.domain == "vacuum" }),
            "data-people" to ids(plan.people),
            "data-outside" to plan.weather.firstOrNull()?.entityId.orEmpty(),
            "data-home" to plan.home,
        ).filter { it.second.isNotEmpty() }.joinToString("") { (key, value) -> " $key=\"${escape(value)}\"" }
        val today = plan.calendars.firstOrNull()?.let { "<p data-today=\"${it.entityId}\"></p>" } ?: "<p data-today></p>"
        return "<header class=\"greeting\" data-view=\"$START\">\n" +
            "  $today\n" +
            "  <h1 class=\"climate\"$sensors><span><span class=\"word\">${escape(words.noReadingsFirst)}</span><span class=\"warmth\"></span></span>" +
            "<span class=\"around\">${escape(words.noReadingsSecond)}</span></h1>\n" +
            "</header>"
    }

    private fun faces(people: List<EntityState>, words: Words): String {
        val faces = people.take(MOST_FACES).joinToString("\n") {
            "    <span class=\"face\" data-person=\"${it.entityId}\">${escape(it.friendlyName.trim().take(1).uppercase())}<img alt=\"\"></span>"
        }
        return "  <a class=\"people\" href=\"#$PEOPLE\" data-view-link=\"$PEOPLE\" aria-label=\"${escape(words.people)}\">\n$faces\n  </a>"
    }

    /** The page fills in the area's picture later; until then, and without one, the room shows its tone. */
    private fun roomCard(room: Room): String {
        val area = room.area?.let { " data-area=\"${escape(it.id)}\"" }.orEmpty()
        val tone = Math.floorMod((room.area?.id ?: room.name).hashCode(), ROOM_TONES) + 1
        val status = room.status(humidity = false)
        val line = if (status.isEmpty()) "" else "<span class=\"status\">${status.joinToString(" · ")}</span>"
        return "  <a class=\"room\" href=\"#${room.view}\" data-view-link=\"${room.view}\"$area>\n" +
            "    <span class=\"picture\" style=\"--tone: var(--room-$tone)\" aria-hidden=\"true\"><img alt=\"\" decoding=\"async\"></span>\n" +
            "    <span class=\"text\"><span class=\"name\">${escape(room.name)}</span>$line</span>\n" +
            "  </a>"
    }

    private fun head(view: String, line: String, title: String) =
        "<header class=\"greeting\" data-view=\"$view\">\n" + (if (line.isEmpty()) "" else "  $line\n") + "  <h1>${escape(title)}</h1>\n</header>"

    /** [where] names the place that the more-info view of its cards shows. */
    private fun section(views: List<String>, heading: String, body: List<String>, where: String? = null, headIn: String? = null): String = buildString {
        append("<section data-view=\"").append(views.joinToString(" ")).append('"')
        if (where != null) append(" data-where=\"").append(escape(where)).append('"')
        append(">\n  <div class=\"section-head\"")
        if (headIn != null) append(" data-in=\"").append(headIn).append('"')
        append("><h2>").append(heading).append("</h2></div>\n")
        body.forEach { append(it.prependIndent("  ")).append('\n') }
        append("</section>")
    }

    /** A heading that reads differently in each view, such as the room's name among all lights and "Lights" in the room. */
    private fun titles(vararg titles: Pair<String, String>) =
        titles.joinToString("") { (view, title) -> "<span data-in=\"$view\">${escape(title)}</span>" }

    private fun count(entities: List<EntityState>, none: String, unit: String? = null) =
        "<span data-count=\"${ids(entities)}\" data-none=\"${escape(none)}\"" + unit?.let { " data-unit=\"${escape(it)}\"" }.orEmpty() + "></span>"

    private fun icon(name: String, extra: String = "") = "<svg class=\"icon${if (extra.isEmpty()) "" else " $extra"}\"><use href=\"#$name\"/></svg>"

    private fun ids(entities: List<EntityState>) = entities.joinToString(" ") { it.entityId }

    /** A name without the name of the place it stands in, such as "Ceiling" for "Kitchen ceiling" in the kitchen. */
    internal fun shortName(name: String, place: String): String {
        if (place.isBlank()) return name
        val left = name.replace(Regex("(?iu)(^|\\s)${Regex.escape(place)}(?=[\\s:,·–-]|$)"), " ")
            .trim(' ', ':', ',', '·', '–', '-').replace(Regex("\\s+"), " ")
        return if (left.isEmpty()) name else left.replaceFirstChar { it.uppercaseChar() }
    }

    /** View names are tokens in a space-separated data-view list. */
    private fun slug(id: String) = id.lowercase().replace(Regex("[^a-z0-9_-]+"), "-").trim('-').ifEmpty { HOME }

    const val START = "start"
    const val FAVORITES = "favorites"
    const val LIGHTS = "lights"
    const val MEDIA = "media"
    const val GROUP = "group"
    const val MORE = "more"
    const val PEOPLE = "people"
    const val INFO = "info"
    private const val HOME = "home"
    private const val SHEET = "favorites-edit"
    private const val SPEAKERS = "speakers"
    private const val SOURCES = "sources"

    /** The progress of a title around the large key of the player: a track, two halves that turn in and a round end. */
    private const val RING = "<span class=\"ring\" aria-hidden=\"true\" hidden><svg viewBox=\"0 0 80 80\"><circle class=\"track\" cx=\"40\" cy=\"40\" " +
        "r=\"38.75\"/><circle class=\"cap\" cx=\"40\" cy=\"1.25\" r=\"1.25\"/></svg><span class=\"half\"><span class=\"sweep\"><svg viewBox=\"0 0 80 80\">" +
        "<circle cx=\"40\" cy=\"40\" r=\"38.75\"/></svg></span></span><span class=\"half\"><span class=\"sweep\"><svg viewBox=\"0 0 80 80\"><circle cx=\"40\" " +
        "cy=\"40\" r=\"38.75\"/></svg></span></span><span class=\"head\"><svg viewBox=\"0 0 80 80\"><circle class=\"cap\" cx=\"40\" cy=\"1.25\" " +
        "r=\"1.25\"/></svg></span></span>"
    private const val START_FAVORITES = 6
    private const val START_TODOS = 2
    private const val MOST_FACES = 5
    private const val MOST_ELSEWHERE = 12
    private const val ROOM_TONES = 6
    private val DEVICES = listOf("switch", "input_boolean", "fan", "cover", "vacuum", "lock", "humidifier", "script")
    private val COUNTED = setOf("switch", "input_boolean", "fan", "humidifier")
}
