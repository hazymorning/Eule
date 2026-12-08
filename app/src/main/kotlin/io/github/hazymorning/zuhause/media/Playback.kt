package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.control.Dropdown
import io.github.hazymorning.zuhause.design.media.PlayerTransport
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * Play or pause on the large key in the middle of a player's sheet, as on the music screen, between the steps back and
 * on ([stepsOf]): a track back and on only while something is loaded, as nothing else has a track to skip; on a TV the
 * arrows left and right while it is on. The key is in the accent only while the player plays.
 */
@Composable
internal fun Transport(player: PlayerUiState, onSend: SendCommand) {
    PlayerTransport(
        isPlaying = player.isPlaying,
        onPlayPause = { onSend(playPause(player), player.subjects, true) },
        onPrevious = previousOf(player, onSend),
        onNext = nextOf(player, onSend),
        steps = stepsOf(player),
        isPending = player.isPending,
        isQuietWhilePaused = true,
    )
}

/** The inputs of a player under their title: the current one in a field that opens all of them in a menu. */
@Composable
internal fun Sources(player: PlayerUiState, onSend: SendCommand, modifier: Modifier = Modifier) {
    val media = player.media
    if (media == null || !player.hasSources) return
    val title = stringResource(R.string.player_source)
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
        SectionHeader(title = title)
        Dropdown(
            options = media.sources,
            selected = media.sources.indexOf(media.source).takeIf { it >= 0 },
            onSelect = { onSend(Command.SelectSource(listOf(player.id), media.sources[it]), player.subjects, true) },
            label = title,
            placeholder = stringResource(R.string.player_source_none),
        )
    }
}

/** Whether the player has inputs to choose from, which [Sources] shows. */
internal val PlayerUiState.hasSources: Boolean
    get() = capabilities.canSelectSource && media?.sources.orEmpty().isNotEmpty()
