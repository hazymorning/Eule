package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.roomSummaries
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.RoomLayout
import io.github.hazymorning.zuhause.room.RoomSummary

/** A room as its edit sheet shows it. */
data class RoomEditUiState(val room: RoomLayout, val summary: RoomSummary)

fun roomEditUiState(state: AppState, id: RoomId): RoomEditUiState? {
    val home = state.home
    val room = state.layout?.run { rooms.find { it.id == id } }
    return if (home == null || room == null) {
        null
    } else {
        RoomEditUiState(room = room, summary = state.roomSummaries(listOf(room), home).single())
    }
}

/** The names of the rooms, to keep a new one apart from them; More is not among them. */
fun roomNames(state: AppState): List<String> = state.layout?.run { rooms.mapNotNull { it.name } }.orEmpty()

/** The pictures the changes and the undo steps name: storing a new one keeps these. */
fun AppState.namedPictures(): Set<String> =
    (changes.changes + changes.undo.flatten())
        .filterIsInstance<LayoutChange.SetBackdrop>()
        .mapTo(mutableSetOf()) { it.image }
