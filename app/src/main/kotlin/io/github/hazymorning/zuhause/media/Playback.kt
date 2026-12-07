package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.control.Dropdown
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.PlayPause
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * Previous, play or pause and next in the middle of a player's sheet; previous and next only while something is loaded,
 * as nothing else has a track to skip.
 */
@Composable
internal fun Transport(player: PlayerUiState, onSend: SendCommand) {
    val capabilities = player.capabilities
    val controls = listOf(player.id)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item, Alignment.CenterHorizontally),
    ) {
        if (capabilities.canSkipPrevious && player.isActive) {
            RoundButton(
                glyph = Glyph.Previous,
                description = stringResource(R.string.player_previous),
                onTap = { onSend(Command.SkipPrevious(controls), player.subjects, true) },
                tone = RoundTone.Clear,
                size = Sizes.button,
            )
        }
        PlayPause(
            isPlaying = player.isPlaying,
            onPlayPause = { onSend(playPause(player), player.subjects, true) },
            isPending = player.isPending,
        )
        if (capabilities.canSkipNext && player.isActive) {
            RoundButton(
                glyph = Glyph.Next,
                description = stringResource(R.string.player_next),
                onTap = { onSend(Command.SkipNext(controls), player.subjects, true) },
                tone = RoundTone.Clear,
                size = Sizes.button,
            )
        }
    }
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
