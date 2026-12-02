package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.layout.LayoutChange

/** Add card: the name of the room cards go to, null for the favourites or More, and every control of the home. */
data class AddCardUiState(val target: String?, val entries: List<Entry>) {
    /** One control of the home: where it shows, null for More, and whether it is where Add card adds already. */
    data class Entry(val control: ControlId, val name: String, val room: String?, val isHere: Boolean)
}

/**
 * Every control of the home for Add card into [target], or into the favourites when it is null: those not there yet
 * first, then by room in the rooms' order and by name. Each is named as its card is, else by its own name or its
 * device's, with the room it shows in.
 */
fun addCardUiState(state: AppState, target: RoomId?): AddCardUiState {
    val home = state.home
    val layout = state.layout
    if (home == null || layout == null) return AddCardUiState(target = null, entries = emptyList())
    val names = home.rooms.associate { it.id to it.name } + layout.rooms.associate { it.id to it.name }
    val order = layout.rooms.map { it.id }
    val shownIn = layout.statusCards.flatMap { card -> card.controls.map { it to card.room } }.toMap()
    val cardNames = layout.statusCards.associate { it.mainControl to it.name }
    val devices = home.devices.associateBy { it.id }
    val here =
        if (target == null) {
            layout.favourites.map { it.mainControl }
        } else {
            layout.rooms
                .find { it.id == target }
                ?.run { shownCards().map { it.mainControl } }
                .orEmpty()
        }.toSet()
    val place = { room: RoomId? -> order.indexOf(room).takeIf { it >= 0 } ?: order.size }
    val entries =
        home.controls.values.map { control ->
            val room = shownIn[control.id] ?: control.room
            val name = cardNames[control.id] ?: control.name.ifEmpty { devices[control.device]?.name.orEmpty() }
            val entry =
                AddCardUiState.Entry(
                    control = control.id,
                    name = name,
                    room = room?.let(names::get),
                    isHere = control.id in here,
                )
            entry to place(room)
        }
    val sorted =
        entries
            .filter { (entry) -> entry.name.isNotBlank() }
            .sortedWith(compareBy({ it.first.isHere }, { it.second }, { it.first.name.lowercase() }))
    val targetName = target?.let { names[it] ?: state.createdName(it) }
    return AddCardUiState(target = targetName, entries = sorted.map { it.first })
}

// A room made a moment ago, before self-setup has placed it, is known by the change that made it.
private fun AppState.createdName(room: RoomId): String? =
    changes.changes
        .filterIsInstance<LayoutChange.CreateRoom>()
        .find { it.room == room }
        ?.name
