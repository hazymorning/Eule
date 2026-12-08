package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.design.navigation.ShownTab
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.haclient.RoomId

/** The tab a key is the place of; null for a room, the pages a step down and the screens before Home. */
val NavKey.tab: Tab?
    get() =
        when (this) {
            HomeKey -> Tab.Home
            FavouritesKey -> Tab.Favourites
            SearchKey -> Tab.Search
            LightsKey -> Tab.Lights
            MusicKey -> Tab.Music
            RemoteKey -> Tab.Remote
            SettingsKey -> Tab.Settings
            else -> null
        }

/** The tab the bottom navigation shows as chosen while [this] is on top: its own, or Home in a room. */
val NavKey?.shownTab: Tab?
    get() = this?.tab ?: Tab.Home.takeIf { this is RoomKey }

/**
 * The key of the tab among [tabs] that the bottom navigation shows as chosen while [this] is on top: its own, a room's
 * where the room has a tab, else Home in a room and on the favourites; null where the navigation is gone.
 */
fun NavKey?.shownTabKey(tabs: List<ShownTab>): String? {
    val home = Tab.Home.name
    return when (this) {
        is RoomKey -> tabs.find { it.room == roomId.value }?.key ?: home
        FavouritesKey -> tabs.find { it.tab == Tab.Favourites }?.key ?: home
        else -> this?.tab?.name
    }
}

/**
 * Shows [tab] as the bottom navigation chooses it: Home stays at the bottom of the stack and at most one other tab lies
 * on it, so Back from a tab chosen there leads Home. A tab that shows already stays as it is, over what lies beneath
 * it; Home again closes the rooms on it. A room's tab opens its room.
 */
fun MutableList<NavKey>.select(tab: ShownTab) {
    val place: NavKey? =
        when (tab.tab) {
            Tab.Home -> null
            Tab.Favourites -> FavouritesKey
            Tab.Search -> SearchKey
            Tab.Lights -> LightsKey
            Tab.Music -> MusicKey
            Tab.Remote -> RemoteKey
            Tab.Room -> tab.room?.let { RoomKey(RoomId(it)) }
            Tab.Settings -> SettingsKey
        }
    if (place != null && lastOrNull() == place) return
    subList(fromIndex = indexOf(HomeKey) + 1, toIndex = size).clear()
    if (place != null) add(place)
}

/**
 * Shows a player's page, Music or the remote ([page]), over whatever shows, as a speaker or a TV opens it, so that Back
 * leads back there; the page lies on the stack once at most.
 */
fun MutableList<NavKey>.openOver(page: NavKey) {
    remove(page)
    add(page)
}
