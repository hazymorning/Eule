package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.NowPlayingBar
import io.github.hazymorning.zuhause.design.media.NowPlayingRow
import io.github.hazymorning.zuhause.design.navigation.DockPart
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * The docked player while something plays or is paused: each music that plays where [isShown] says the screen does not
 * show it already, the one that started last ([startOrder]'s first) in front, with where it plays ("Living Room and
 * Office"). Where several play, chips under it name each, a speaker that plays alone by its name and a group by where
 * it plays, and a tap on one or a sideways swipe shows another. It is the top part of the dock; a tap opens the music
 * shown ([onOpen]): a speaker in Music, with its music on top, a TV in its sheet.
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
    val groups = speakerGroups(players)
    val playing =
        startOrder
            .filter(isShown)
            .mapNotNull { id -> groups.find { it.leader.id == id } ?: players.find { it.id == id }?.let(::alone) }
    // While the bar goes, it keeps the music it showed last.
    var shown by remember { mutableStateOf(playing) }
    if (playing.isNotEmpty()) shown = playing
    DockPart(isShown = playing.isNotEmpty(), modifier = modifier) {
        val music = shown
        val names = music.map { group -> if (group.isGroup) placeOf(group) else group.leader.name }
        NowPlayingBar(keys = music.map { it.leader.id.value }, names = names) { index ->
            val group = music[index]
            Bar(bar = group.leader, place = placeOf(group), onSend = onSend, onOpen = onOpen)
        }
    }
}

// A player that plays alone, as a group of one.
private fun alone(player: PlayerUiState): SpeakerGroupUiState = SpeakerGroupUiState(listOf(player))

@Composable
private fun Bar(bar: PlayerUiState, place: String, onSend: SendCommand, onOpen: (ControlId) -> Unit) {
    val media = bar.media
    NowPlayingRow(
        title = titleOf(bar),
        detail = listOfNotNull(place, media?.artist?.takeIf { bar.isActive }).joinToString(Formats.SEPARATOR),
        isPlaying = bar.isPlaying,
        onPlayPause = { onSend(playPause(bar), bar.subjects, true) },
        onTap = { onOpen(bar.id) },
        cover = rememberCover(media?.picture?.takeIf { bar.isActive })?.image,
        glyph = if (bar.isTv) Glyph.Tv else Glyph.Speaker,
        steps = stepsOf(bar),
        onPrevious = previousOf(bar, onSend),
        onNext = nextOf(bar, onSend),
    )
}
