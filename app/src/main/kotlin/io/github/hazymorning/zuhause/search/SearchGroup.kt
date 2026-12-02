package io.github.hazymorning.zuhause.search

import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.room.RoomSummary

/** The cards of one room that a search found, under the room's name. */
data class SearchGroup(val room: RoomSummary, val cards: List<CardUiState>)
