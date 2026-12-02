package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.card.CardUiState

/** One section of a room and its cards, in the layout's order. */
data class RoomSection(val kind: SectionKind, val cards: List<CardUiState>)
