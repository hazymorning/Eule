package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaCard
import io.github.hazymorning.zuhause.feature.PlayerUiState

/**
 * A player across the full width, on Music, in a room and among the favourites: [source] names it, and the button on
 * the back of its card opens it through [onOpen], a speaker in Music and a TV in its sheet. Play, pause, the steps back
 * and on, a TV's arrows, and the volume show their effect at once; [hasVolume] is false where the volume shows
 * elsewhere on the screen. On Music a group plays as one: its leader's card, with the [group]'s volume. In edit mode
 * ([isEditing]) the card shows its front, with the grip where its chevron stands.
 */
@Composable
fun PlayerCard(
    player: PlayerUiState,
    onSend: SendCommand,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    source: String = player.name,
    hasVolume: Boolean = true,
    group: SpeakerGroupUiState = SpeakerGroupUiState(listOf(player)),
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
        cover = rememberCover(player.media?.picture?.takeIf { player.isActive }),
        glyph = if (player.isTv) Glyph.Tv else Glyph.Speaker,
        onPrevious = previousOf(player, onSend),
        onNext = nextOf(player, onSend),
        steps = stepsOf(player),
        volume = rememberGroupVolume(group, onSend)?.takeIf { hasVolume },
        isPending = player.isPending,
        error = player.error?.let { errorText(it) },
        isEditing = isEditing,
    )
}
