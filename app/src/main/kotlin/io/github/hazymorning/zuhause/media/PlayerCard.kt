package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaCard
import io.github.hazymorning.zuhause.feature.PlayerUiState

/**
 * A player across the full width, in a room and among the favourites, and Music's speakers in edit mode: [source] names
 * it, its keys at its end play, pause and step back and on, through the tracks or a TV's arrows, and a tap elsewhere on
 * its card opens it through [onOpen], a speaker in Music and a TV in its sheet, where the volume is as well. In edit
 * mode ([isEditing]) the grip stands where its keys do.
 */
@Composable
fun PlayerCard(
    player: PlayerUiState,
    onSend: SendCommand,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    source: String = player.name,
    isEditing: Boolean = false,
) {
    MediaCard(
        source = source,
        title = titleOf(player),
        isPlaying = player.isPlaying,
        onPlayPause = { onSend(playPause(player), player.subjects, true) },
        onTap = onOpen,
        modifier = modifier,
        detail = player.media?.artist?.takeIf { player.isActive },
        cover = rememberCover(player.media?.picture?.takeIf { player.isActive })?.image,
        glyph = if (player.isTv) Glyph.Tv else Glyph.Speaker,
        isPending = player.isPending,
        error = player.error?.let { errorText(it) },
        isEditing = isEditing,
        steps = stepsOf(player),
        onPrevious = previousOf(player, onSend),
        onNext = nextOf(player, onSend),
    )
}
