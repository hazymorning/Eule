package io.github.hazymorning.zuhause

import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.design.navigation.Tab

/** The tab a key is the place of; null for a room, Settings and the screens before Home. */
val NavKey.tab: Tab?
    get() =
        when (this) {
            HomeKey -> Tab.Home
            LightsKey -> Tab.Lights
            MusicKey -> Tab.Music
            RemoteKey -> Tab.Remote
            else -> null
        }

/** The tab the bottom navigation shows as chosen while [this] is on top: its own, or Home in a room. */
val NavKey?.shownTab: Tab?
    get() = this?.tab ?: Tab.Home.takeIf { this is RoomKey }

/**
 * Shows [tab] as the bottom navigation chooses it: Home stays at the bottom of the stack and at most one other tab lies
 * on it, so Back from a tab chosen there leads Home. A tab that shows already stays as it is, over what lies beneath
 * it; Home again closes the rooms on it.
 */
fun MutableList<NavKey>.select(tab: Tab) {
    if (tab != Tab.Home && lastOrNull()?.tab == tab) return
    subList(fromIndex = indexOf(HomeKey) + 1, toIndex = size).clear()
    when (tab) {
        Tab.Home -> Unit
        Tab.Lights -> add(LightsKey)
        Tab.Music -> add(MusicKey)
        Tab.Remote -> add(RemoteKey)
    }
}

/**
 * Shows Music over whatever shows, as a speaker opens it, so that Back leads back there; Music lies on the stack once at
 * most.
 */
fun MutableList<NavKey>.openMusic() {
    remove(MusicKey)
    add(MusicKey)
}
