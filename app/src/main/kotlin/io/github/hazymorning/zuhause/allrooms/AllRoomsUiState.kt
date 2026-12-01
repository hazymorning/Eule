package io.github.hazymorning.zuhause.allrooms

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.areControlsDisabled
import io.github.hazymorning.zuhause.backdrop.BackdropUiState
import io.github.hazymorning.zuhause.backdrop.backdropUiState
import io.github.hazymorning.zuhause.backdrop.generatedRoomSeeds
import io.github.hazymorning.zuhause.connectionNotice
import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.haclient.Level
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.roomSummary
import kotlin.math.abs

/**
 * All rooms (screens 2): the rooms by level, in level order, each under its level's name. A null name heads the rooms
 * without a level ("Other rooms"), or, when no room has a level, the one group without a heading.
 */
data class AllRoomsUiState(
    val notice: ConnectionNotice?,
    val levels: List<Pair<String?, List<RoomSummary>>>,
    val hasLevels: Boolean,
    val isDisabled: Boolean,
    val backdrop: BackdropUiState,
)

fun allRoomsUiState(state: AppState): AllRoomsUiState {
    val home = state.home
    val seeds = generatedRoomSeeds(home?.rooms.orEmpty(), state.changes)
    val levelOf = home?.rooms.orEmpty().associate { it.id to it.level }
    val levels = home?.levels.orEmpty().associateBy { it.id }
    val rooms =
        if (home == null) {
            emptyList()
        } else {
            val shown = state.layout?.shownRooms().orEmpty()
            shown.map { roomSummary(it, home, state.backdropUiState(it.id, seeds)) }
        }
    val (more, others) = rooms.partition { it.id == RoomId.More }
    val byLevel = others.groupBy { room -> levelOf[room.id]?.let(levels::get) }
    val ordered = byLevel.keys.filterNotNull().sortedWith(levelOrder)
    val grouped = ordered.map { it.name to byLevel.getValue(it) } + (null to byLevel[null].orEmpty() + more)
    return AllRoomsUiState(
        notice = state.connectionNotice(),
        levels = grouped.filter { it.second.isNotEmpty() },
        hasLevels = ordered.isNotEmpty(),
        isDisabled = state.areControlsDisabled,
        backdrop = state.backdropUiState(room = null, seeds = seeds),
    )
}

// From the ground floor up, then the basements downwards, then the levels without a number (screens 1.6).
private val levelOrder: Comparator<Level> =
    compareBy({ it.number == null }, { it.number.orZero() < 0 }, { abs(it.number.orZero()) }, { it.name })

private fun Int?.orZero(): Int = this ?: 0
