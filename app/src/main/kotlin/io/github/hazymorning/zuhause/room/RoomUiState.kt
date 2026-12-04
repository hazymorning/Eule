package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.editableCards
import io.github.hazymorning.zuhause.home.roomSummaries

/** A room: its hero, then its cards in sections, with the hidden ones that edit mode shows faintly. */
data class RoomUiState(val summary: RoomSummary, val sections: List<RoomSection>)

/** [room] in [state]; null once the room is gone. */
fun roomUiState(state: AppState, room: RoomId): RoomUiState? {
    val home = state.home
    val layout = state.layout?.run { rooms.find { it.id == room } }
    if (home == null || layout == null) return null
    val cards = layout.editableCards().map { cardUiState(it, home, roomName = null) }
    return RoomUiState(
        summary = state.roomSummaries(listOf(layout), home).single(),
        sections =
        cards
            .groupBy { it.type.section }
            .map { (kind, sectionCards) -> RoomSection(kind, sectionCards) }
            .sortedBy { it.kind },
    )
}

private val CardType.section: SectionKind
    get() =
        when (this) {
            CardType.Light -> SectionKind.Lighting
            CardType.Media -> SectionKind.Media
            CardType.Climate, CardType.Cover -> SectionKind.ClimateAndShading
            CardType.Scene -> SectionKind.Scenes
            CardType.Lock, CardType.Detector, CardType.Sensor, CardType.Camera -> SectionKind.SecurityAndSensors
            CardType.Switch, CardType.Vacuum, CardType.Generic -> SectionKind.Other
        }
