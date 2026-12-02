package io.github.hazymorning.zuhause.media

/** The speakers playing with [members]' first, then those that could join them. */
data class SpeakerGroupUiState(val members: List<PlayerUiState>, val ungrouped: List<PlayerUiState>) {
    val leader: PlayerUiState get() = members.first()
}
