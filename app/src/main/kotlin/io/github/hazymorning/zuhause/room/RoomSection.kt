package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * One section of a room and its cards, in the layout's order, in the [form] edit mode gave it: a grid, or a row that
 * scrolls sideways.
 */
data class RoomSection(val kind: SectionKind, val cards: List<CardUiState>, val form: SectionForm = SectionForm.Grid)
