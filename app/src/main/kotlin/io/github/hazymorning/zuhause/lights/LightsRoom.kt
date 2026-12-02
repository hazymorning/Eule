package io.github.hazymorning.zuhause.lights

import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.room.RoomSummary

/** A room's light cards on Lights, and the switch of them all; [removed] are those taken out of Lights. */
data class LightsRoom(
    val summary: RoomSummary,
    val cards: List<CardUiState>,
    val removed: List<CardUiState> = emptyList(),
) {
    val isAnyOn: Boolean get() = cards.any { it.isOn }
    val controls: List<ControlId> get() = cards.flatMap { it.controls }
}
