package io.github.hazymorning.zuhause.room

import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SceneStrategy
import androidx.navigation3.scene.SceneStrategyScope
import io.github.hazymorning.zuhause.haclient.RoomId

/** A room opens over the scene beneath it (room transition decision 5.2). */
class RoomOverlayStrategy(private val transitions: RoomTransitions) : SceneStrategy<NavKey> {
    override fun SceneStrategyScope<NavKey>.calculateScene(entries: List<NavEntry<NavKey>>): Scene<NavKey>? {
        val room = entries.lastOrNull() ?: return null
        val roomId = room.metadata[ROOM] as? RoomId
        val below = entries.dropLast(1)
        return if (roomId == null || below.isEmpty()) {
            null
        } else {
            RoomOverlay(room = room, roomId = roomId, below = below, transitions = transitions, onBack = onBack)
        }
    }
}

/** The metadata of a room's entry: the strategy sees entries, not their keys. */
fun roomMetadata(room: RoomId): Map<String, Any> = mapOf(ROOM to room)

private const val ROOM = "room"
