package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.media.NowPlayingBar
import io.github.hazymorning.zuhause.design.navigation.DockPart
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * The docked player while something plays or is paused: the player that started last, [startOrder]'s first, where
 * [isShown] says the screen does not show it already, with where it plays ("Living Room and Office"). It is the top
 * part of the dock; a tap opens it ([onOpen]): a speaker in Music, with its music on top, a TV in its sheet.
 */
@Composable
fun PlayerBar(
    players: List<PlayerUiState>,
    startOrder: List<ControlId>,
    onSend: SendCommand,
    onOpen: (ControlId) -> Unit,
    modifier: Modifier = Modifier,
    isShown: (ControlId) -> Boolean = { true },
) {
    val player = startOrder.firstNotNullOfOrNull { id -> players.find { it.id == id } }?.takeIf { isShown(it.id) }
    var shown by remember { mutableStateOf(player) }
    if (player != null) shown = player
    DockPart(isShown = player != null, modifier = modifier) {
        shown?.let { bar ->
            val group = speakerGroups(players).find { it.leader.id == bar.id } ?: SpeakerGroupUiState(listOf(bar))
            Bar(bar = bar, place = placeOf(group), onSend = onSend, onOpen = onOpen)
        }
    }
}

@Composable
private fun Bar(bar: PlayerUiState, place: String, onSend: SendCommand, onOpen: (ControlId) -> Unit) {
    val media = bar.media
    NowPlayingBar(
        title = titleOf(bar),
        detail =
        listOfNotNull(place, media?.artist)
            .joinToString(Formats.SEPARATOR),
        isPlaying = bar.isPlaying,
        onPlayPause = { onSend(playPause(bar), bar.subjects, true) },
        onNext = nextOf(bar, onSend),
        onTap = { onOpen(bar.id) },
        cover = rememberCover(media?.picture),
    )
}
