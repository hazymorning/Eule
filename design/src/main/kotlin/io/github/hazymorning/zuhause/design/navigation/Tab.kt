package io.github.hazymorning.zuhause.design.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.icon.Glyph

/**
 * The places the bottom navigation can lead to: Home, the favourites, search, Music, the remote and Lights, rooms the
 * user puts there ([Room], one tab per room), and Settings, which always closes the row ([settingsTab]).
 */
public enum class Tab(
    internal val glyph: Glyph,
    @param:StringRes internal val label: Int,
    internal val testTag: String,
) {
    Home(glyph = Glyph.Home, label = R.string.navigation_home, testTag = TestTags.TAB_HOME),
    Favourites(glyph = Glyph.Star, label = R.string.navigation_favourites, testTag = TestTags.TAB_FAVOURITES),
    Search(glyph = Glyph.Search, label = R.string.navigation_search, testTag = TestTags.TAB_SEARCH),
    Music(glyph = Glyph.Music, label = R.string.navigation_music, testTag = TestTags.TAB_MUSIC),
    Remote(glyph = Glyph.Remote, label = R.string.navigation_remote, testTag = TestTags.TAB_REMOTE),
    Lights(glyph = Glyph.Lights, label = R.string.navigation_lights, testTag = TestTags.TAB_LIGHTS),
    Room(glyph = Glyph.Presence, label = R.string.navigation_room, testTag = TestTags.TAB_ROOM),
    Settings(glyph = Glyph.Settings, label = R.string.navigation_settings, testTag = TestTags.TAB_SETTINGS),
}

/**
 * A tab as the bottom navigation shows it: [glyph] is the one chosen for it, its own by default. A room's tab names
 * its [room] and the room's [name].
 */
public data class ShownTab(
    public val tab: Tab,
    public val glyph: Glyph = tab.glyph,
    public val room: String? = null,
    public val name: String? = null,
) {
    /** What tells this tab from the others, as it is stored: its place's name, or a room's id after "room:". */
    public val key: String get() = if (room != null) ROOM_KEY + room else tab.name
}

/** The tabs a new home starts with, each with its own glyph: Home, Music, the remote and Lights. */
public val defaultTabs: List<ShownTab> = listOf(Tab.Home, Tab.Music, Tab.Remote, Tab.Lights).map(::ShownTab)

/**
 * Settings' tab, the last of the bottom navigation whatever the tabs chosen: it is none of them, so it is never moved,
 * taken out or given another glyph, and edit mode leaves it as it is.
 */
public val settingsTab: ShownTab = ShownTab(Tab.Settings)

/** The most tabs the user puts in the bottom navigation: with Settings after them, each stays wide enough for a thumb. */
public const val MOST_TABS: Int = 5

/** The glyphs a tab can wear: calm outlines of the home, its rooms, its music and its lights. Each is on one tab. */
public val tabGlyphs: List<Glyph> =
    listOf(
        Glyph.Home,
        Glyph.Star,
        Glyph.Search,
        Glyph.Presence,
        Glyph.Music,
        Glyph.Speaker,
        Glyph.Receiver,
        Glyph.Remote,
        Glyph.Tv,
        Glyph.Lights,
        Glyph.LightFloor,
        Glyph.Illuminance,
        Glyph.Scene,
        Glyph.Thermostat,
        Glyph.Heating,
        Glyph.Blind,
        Glyph.Camera,
        Glyph.Vacuum,
        Glyph.Energy,
    )

/**
 * The tabs as edit mode arranged them, from the keys stored for them, each tab's to its glyph's, in their order: the
 * default tabs while none is stored. A key that names no place, a room not among [rooms] (id to name), Settings, which
 * the navigation adds itself, a tab named again and a glyph outside [tabGlyphs] are passed over; Home is always there,
 * first unless moved, and past [MOST_TABS] the rest are left out. A glyph that an earlier tab wears already gives way
 * to the tab's own, or else to the first one free, so that no two tabs look alike.
 */
public fun shownTabs(chosen: List<Pair<String, String>>, rooms: Map<String, String> = emptyMap()): List<ShownTab> {
    if (chosen.isEmpty()) return defaultTabs
    val named =
        chosen.mapNotNull { (key, glyph) ->
            val wanted = tabGlyphs.find { it.name == glyph }
            val room = key.removePrefix(ROOM_KEY).takeIf { key.startsWith(ROOM_KEY) }
            when {
                room != null -> rooms[room]?.let { name -> ShownTab(Tab.Room, Tab.Room.glyph, room, name) to wanted }
                else -> choosablePlaces.find { it.name == key }?.let { ShownTab(it) to wanted }
            }
        }.distinctBy { it.first.key }
    val withHome = if (named.any { it.first.tab == Tab.Home }) named else listOf(ShownTab(Tab.Home) to null) + named
    val worn = mutableSetOf<Glyph>()
    return withHome.take(MOST_TABS).map { (tab, wanted) ->
        val glyph = listOfNotNull(wanted, tab.tab.glyph).firstOrNull { it !in worn } ?: tabGlyphs.first { it !in worn }
        worn += glyph
        tab.copy(glyph = glyph)
    }
}

/** The tab's name, as the bottom navigation tells it to TalkBack and edit mode lists it: a room's own. */
@Composable
public fun tabName(tab: ShownTab): String = tab.name ?: stringResource(tab.tab.label)

/** A place's name, as the list of places to add to the bottom navigation shows it. */
@Composable
public fun tabName(tab: Tab): String = stringResource(tab.label)

/** The tabs with the one of [key] set down before [before], else after [after], as a drop between the two leaves it. */
public fun List<ShownTab>.moved(key: String, before: String?, after: String?): List<ShownTab> {
    val moving = firstOrNull { it.key == key } ?: return this
    val rest = filter { it.key != key }.toMutableList()
    val index =
        when {
            before != null -> rest.indexOfFirst { it.key == before }.takeIf { it >= 0 }
            after != null -> rest.indexOfFirst { it.key == after }.takeIf { it >= 0 }?.plus(1)
            else -> null
        }
    rest.add(index ?: rest.size, moving)
    return rest
}

/** The tabs with the one of [key] wearing [glyph]. */
public fun List<ShownTab>.withGlyph(key: String, glyph: Glyph): List<ShownTab> =
    map { if (it.key == key) it.copy(glyph = glyph) else it }

/** The glyphs the tab of [key] can wear among these tabs: its own and those no other tab wears. */
public fun List<ShownTab>.glyphsFor(key: String): List<Glyph> {
    val worn = filter { it.key != key }.map { it.glyph }.toSet()
    return tabGlyphs.filter { it !in worn }
}

/** These tabs and [tab] at their end, wearing its own glyph if no tab wears it yet, else the first one free. */
public fun List<ShownTab>.added(tab: ShownTab): List<ShownTab> {
    if (size >= MOST_TABS || any { it.key == tab.key }) return this
    val worn = map { it.glyph }.toSet()
    val glyph = listOf(tab.tab.glyph).plus(tabGlyphs).first { it !in worn }
    return this + tab.copy(glyph = glyph)
}

/** These tabs without the one of [key]; Home stays. */
public fun List<ShownTab>.removed(key: String): List<ShownTab> = filter { it.key != key || it.tab == Tab.Home }

/** The places a tab of their own can be chosen for, each once: all but a room, which has one per room, and Settings. */
public val choosablePlaces: List<Tab> = Tab.entries.filter { it != Tab.Room && it != Tab.Settings }

private const val ROOM_KEY = "room:"
