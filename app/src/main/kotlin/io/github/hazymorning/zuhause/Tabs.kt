package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.design.navigation.Tab

/** The tab a key is the place of; null for a room, Settings and the screens before Home. */
val NavKey.tab: Tab?
    get() =
        when (this) {
            HomeKey -> Tab.Home
            MusicKey -> Tab.Music
            RemoteKey -> Tab.Remote
            LightsKey -> Tab.Lights
            FavouritesKey -> Tab.Favourites
            else -> null
        }

/** The tab the bottom navigation shows as chosen while [this] is on top: its own, or Home in a room. */
val NavKey?.shownTab: Tab?
    get() = this?.tab ?: Tab.Home.takeIf { this is RoomKey }

/**
 * Shows [tab]: Home stays at the bottom of the stack and at most one other tab lies on it, so Back from any tab leads
 * Home. Home again closes the rooms on it.
 */
fun MutableList<NavKey>.select(tab: Tab) {
    subList(fromIndex = indexOf(HomeKey) + 1, toIndex = size).clear()
    when (tab) {
        Tab.Home -> Unit
        Tab.Music -> add(MusicKey)
        Tab.Remote -> add(RemoteKey)
        Tab.Lights -> add(LightsKey)
        Tab.Favourites -> add(FavouritesKey)
    }
}
