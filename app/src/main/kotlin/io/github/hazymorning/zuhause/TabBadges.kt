package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.card.roomOff
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.TabBadge
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.room.roomUiState

/**
 * What the bottom navigation's tabs show at their icons while something in their place is on, by the tab's key: on
 * Lights how many lights are on, as its head counts them; a dot on Music while music plays, on the remote while a TV
 * it drives is on, and on a room's tab while the room is in use, as its power button shows it. Home and the
 * favourites, which show the whole home at once, search and Settings have none.
 */
fun AppState.tabBadges(): Map<String, TabBadge> {
    val all by lazy { players(this) }
    return tabs.mapNotNull { tab ->
        val badge =
            when (tab.tab) {
                Tab.Lights -> lightsUiState(this).lightsOn.size.takeIf { it > 0 }?.let(TabBadge::Count)
                Tab.Music -> TabBadge.Dot.takeIf { all.any { it.isSpeaker && it.isPlaying } }
                Tab.Remote -> {
                    val removed = layout?.run { remote.hidden }.orEmpty()
                    TabBadge.Dot.takeIf { remoteUiState(all, picked = null, removed = removed).tvs.any { !it.isOff } }
                }
                Tab.Room -> TabBadge.Dot.takeIf { tab.room?.let { isInUse(RoomId(it)) } == true }
                Tab.Home, Tab.Favourites, Tab.Search, Tab.Settings -> null
            }
        badge?.let { tab.key to it }
    }.toMap()
}

// Whether a light is on in [room] or its music plays, among the cards it shows.
private fun AppState.isInUse(room: RoomId): Boolean {
    val cards = roomUiState(this, room)?.sections.orEmpty().flatMap { it.cards }.filter { !it.isHidden }
    return roomOff(cards)?.isActive == true
}
