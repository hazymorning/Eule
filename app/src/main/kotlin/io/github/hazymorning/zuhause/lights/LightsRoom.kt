package io.github.hazymorning.zuhause.lights

import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.room.RoomSummary

/** A room's light cards on Lights. */
data class LightsRoom(val summary: RoomSummary, val cards: List<CardUiState>)
