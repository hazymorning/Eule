package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.ResetScope
import io.github.hazymorning.zuhause.layout.compact
import io.github.hazymorning.zuhause.layout.counted
import io.github.hazymorning.zuhause.layout.reset

/**
 * Back to automatic: [room] alone, or everything when it is null, as one edit step. Home Assistant is never touched;
 * the accent from Settings stays, and so does a room the user made, emptied.
 */
fun App.reset(room: RoomId?) {
    reduce { state ->
        val generated = state.generated
        if (generated == null) {
            state
        } else {
            val record = state.changes
            val reset = record.reset(scopeOf(room), generated)
            val kept = record.changes.filter { it.isKeptBy(room) && it !in reset.changes }
            state.copy(changes = if (kept.isEmpty()) reset else reset.copy(changes = reset.changes + kept))
        }
    }
}

/** How many of the user's changes a reset of [room], or of everything when it is null, takes back. */
fun AppState.resetCount(room: RoomId?): Int {
    val generated = generated ?: return 0
    val all = changes.changes.compact(generated)
    val left = all.reset(scopeOf(room), generated).toSet()
    return all.counted(generated).count { it !in left && !it.isKeptBy(room) }
}

private fun scopeOf(room: RoomId?): ResetScope = room?.let(ResetScope::Room) ?: ResetScope.Everything

// A reset keeps the accent and the corners, settings of their own, and the room it resets if the user made it.
private fun LayoutChange.isKeptBy(room: RoomId?): Boolean {
    val isOwnRoom = this is LayoutChange.CreateRoom && this.room == room
    return this is LayoutChange.SetAccent || this is LayoutChange.SetCorners || isOwnRoom
}
