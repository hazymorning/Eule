package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.media.MediaCard
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A player across the full width, on Music, in a room and among the favourites: [source] names it, a tap opens its
 * sheet through [onOpen]. Play, pause, next and the volume show their effect at once; [hasVolume] is false where the
 * volume shows elsewhere on the screen. On Music a group plays as one: its leader's card, with the [group]'s volume.
 * In edit mode ([isEditing]) the grip stands for the transport.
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
    val capabilities = player.capabilities
    MediaCard(
        source = source,
        title = titleOf(player),
        isPlaying = player.isPlaying,
        onPlayPause = { onSend(playPause(player), player.subjects, true) },
        onTap = onOpen,
        modifier = modifier,
        detail = player.media?.artist?.takeIf { player.isActive },
        cover = rememberCover(player.media?.picture?.takeIf { player.isActive }),
        onNext =
        { onSend(Command.SkipNext(listOf(player.id)), player.subjects, true) }
            .takeIf { capabilities.canSkipNext && player.isActive },
        volume = rememberGroupVolume(group, onSend)?.takeIf { hasVolume },
        isPending = player.isPending,
        error = player.error?.let { errorText(it) },
        isEditing = isEditing,
    )
}
