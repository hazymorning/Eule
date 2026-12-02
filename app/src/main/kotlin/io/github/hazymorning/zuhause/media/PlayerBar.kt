package io.github.hazymorning.zuhause.media

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.media.NowPlayingBar
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * The floating player while something plays or is paused: the player that started last, [startOrder]'s first. Hidden,
 * it stays away until that playback changes: another player, track or play state. A tap opens its sheet.
 */
@Composable
fun PlayerBar(
    players: List<PlayerUiState>,
    startOrder: List<ControlId>,
    onSend: SendCommand,
    onOpen: (ControlId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val player = startOrder.firstNotNullOfOrNull { id -> players.find { it.id == id } }
    val playback = player?.run { listOf(id.value, media?.phase, media?.title).joinToString(Formats.SEPARATOR) }
    var hidden by rememberSaveable { mutableStateOf<String?>(null) }
    var shown by remember { mutableStateOf(player) }
    if (player != null) shown = player
    AnimatedVisibility(
        visible = player != null && playback != hidden,
        modifier = modifier,
        enter = slideInVertically(Motion.state()) { it } + fadeIn(Motion.fade()),
        exit = slideOutVertically(Motion.state()) { it } + fadeOut(Motion.fade()),
    ) {
        shown?.let { bar ->
            val group = speakerGroups(players).find { it.leader.id == bar.id } ?: SpeakerGroupUiState(listOf(bar))
            Bar(bar = bar, name = nameOf(group), onSend = onSend, onHide = { hidden = playback }, onOpen = onOpen)
        }
    }
}

@Composable
private fun Bar(
    bar: PlayerUiState,
    name: String,
    onSend: SendCommand,
    onHide: () -> Unit,
    onOpen: (ControlId) -> Unit,
) {
    val media = bar.media
    val elapsed = rememberElapsed(media)
    val duration = media?.takeIf { it.hasProgress }?.duration
    NowPlayingBar(
        title = titleOf(bar),
        detail =
        listOfNotNull(name, media?.artist)
            .joinToString(Formats.SEPARATOR),
        isPlaying = bar.isPlaying,
        onPlayPause = { onSend(playPause(bar), bar.subjects, true) },
        onHide = onHide,
        onTap = { onOpen(bar.id) },
        cover = rememberCover(media?.picture),
        progress = duration?.let { length -> { ((elapsed.value ?: 0.0) / length).toFloat() } },
    )
}
