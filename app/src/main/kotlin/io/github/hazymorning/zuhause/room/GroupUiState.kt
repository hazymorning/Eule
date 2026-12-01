package io.github.hazymorning.zuhause.room

import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.layout.GroupTopic

/**
 * A group of a room (screens 3.2): headed with its [name], else with its [topic]'s name, else, as a room's one
 * unnamed group, with no heading.
 */
data class GroupUiState(val key: String, val name: String?, val topic: GroupTopic?, val cards: List<CardUiState>)
