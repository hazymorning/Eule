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
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.control.Dropdown
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.media.PlayPause
import io.github.hazymorning.zuhause.design.media.stepActions
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * Play or pause in the middle of a player's sheet, between the steps back and on ([stepsOf]): a track back and on only
 * while something is loaded, as nothing else has a track to skip; on a TV the arrows left and right while it is on.
 */
@Composable
internal fun Transport(player: PlayerUiState, onSend: SendCommand) {
    val (previous, next) =
        stepActions(steps = stepsOf(player), onPrevious = previousOf(player, onSend), onNext = nextOf(player, onSend))
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item, Alignment.CenterHorizontally),
    ) {
        previous?.let { Step(it) }
        PlayPause(
            isPlaying = player.isPlaying,
            onPlayPause = { onSend(playPause(player), player.subjects, true) },
            isPending = player.isPending,
        )
        next?.let { Step(it) }
    }
}

// A step back or on beside the sheet's play, without a face.
@Composable
private fun Step(step: CardAction.Tap) {
    RoundButton(
        glyph = step.glyph,
        description = step.description,
        onTap = step.onTap,
        tone = RoundTone.Clear,
        size = Sizes.button,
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
