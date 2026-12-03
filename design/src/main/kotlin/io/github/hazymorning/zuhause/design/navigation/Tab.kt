package io.github.hazymorning.zuhause.design.navigation

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.icon.Glyph

/** The four places of the bottom navigation, in its own order; Settings can arrange them otherwise. */
public enum class Tab(
    internal val glyph: Glyph,
    @param:StringRes internal val label: Int,
    internal val testTag: String,
) {
    Home(glyph = Glyph.Home, label = R.string.navigation_home, testTag = TestTags.TAB_HOME),
    Music(glyph = Glyph.Music, label = R.string.navigation_music, testTag = TestTags.TAB_MUSIC),
    Remote(glyph = Glyph.Remote, label = R.string.navigation_remote, testTag = TestTags.TAB_REMOTE),
    Lights(glyph = Glyph.Lights, label = R.string.navigation_lights, testTag = TestTags.TAB_LIGHTS),
}

/** A tab as the bottom navigation shows it: [glyph] is the one chosen for it in Settings, its own by default. */
public data class ShownTab(public val tab: Tab, public val glyph: Glyph = tab.glyph)

/** The tabs in their own order, each with its own glyph. */
public val defaultTabs: List<ShownTab> = Tab.entries.map(::ShownTab)

/** The glyphs a tab can wear: calm outlines of the home, its music and its lights. Each is on one tab at most. */
public val tabGlyphs: List<Glyph> =
    listOf(
        Glyph.Home,
        Glyph.Star,
        Glyph.Presence,
        Glyph.Music,
        Glyph.Speaker,
        Glyph.Receiver,
        Glyph.Remote,
        Glyph.Tv,
        Glyph.Lights,
        Glyph.LightFloor,
        Glyph.Illuminance,
    )

/**
 * The tabs as Settings arranged them, from the names stored for them, each tab's to its glyph's, in their order. A
 * name that names no tab, a tab named again and a glyph outside [tabGlyphs] are passed over; the tabs not named follow
 * in their own order. A glyph that an earlier tab wears already gives way to the tab's own, or else to the first one
 * free, so that no two tabs look alike.
 */
public fun shownTabs(chosen: List<Pair<String, String>>): List<ShownTab> {
    val named =
        chosen.mapNotNull { (tab, glyph) ->
            Tab.entries.find { it.name == tab }?.let { it to tabGlyphs.find { shape -> shape.name == glyph } }
        }
    val order = (named.map { it.first } + Tab.entries).distinct()
    val wanted = named.distinctBy { it.first }.toMap()
    val worn = mutableSetOf<Glyph>()
    return order.map { tab ->
        val glyph =
            listOfNotNull(wanted[tab], tab.glyph).firstOrNull { it !in worn }
                ?: tabGlyphs.first { it !in worn }
        worn += glyph
        ShownTab(tab = tab, glyph = glyph)
    }
}

/** The tab's name, as the bottom navigation tells it to TalkBack and Settings lists it. */
@Composable
public fun tabName(tab: Tab): String = stringResource(tab.label)

/** The tabs with [tab] set down before [before], else after [after], as a drop between the two leaves it. */
public fun List<ShownTab>.moved(tab: Tab, before: Tab?, after: Tab?): List<ShownTab> {
    val moving = firstOrNull { it.tab == tab } ?: return this
    val rest = filter { it.tab != tab }.toMutableList()
    val index =
        when {
            before != null -> rest.indexOfFirst { it.tab == before }.takeIf { it >= 0 }
            after != null -> rest.indexOfFirst { it.tab == after }.takeIf { it >= 0 }?.plus(1)
            else -> null
        }
    rest.add(index ?: rest.size, moving)
    return rest
}

/** The tabs with [tab] wearing [glyph]. */
public fun List<ShownTab>.withGlyph(tab: Tab, glyph: Glyph): List<ShownTab> =
    map { if (it.tab == tab) it.copy(glyph = glyph) else it }

/** The glyphs [tab] can wear among these tabs: its own and those no other tab wears. */
public fun List<ShownTab>.glyphsFor(tab: Tab): List<Glyph> {
    val worn = filter { it.tab != tab }.map { it.glyph }.toSet()
    return tabGlyphs.filter { it !in worn }
}
