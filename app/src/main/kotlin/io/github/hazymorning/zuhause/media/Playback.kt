package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * The inputs of a player, as every choice on a sheet is made: a row that names them and shows the current one, which
 * unfolds them all under it, on a sheet's quiet face for rows.
 */
@Composable
internal fun Sources(player: PlayerUiState, onSend: SendCommand, modifier: Modifier = Modifier) {
    val media = player.media
    if (media == null || !player.hasSources) return
    val label = stringResource(R.string.player_source)
    val none = stringResource(R.string.player_source_none)
    val row =
        @Composable {
            DropdownRow(
                label = label,
                options = media.sources,
                selected = media.sources.indexOf(media.source).takeIf { it >= 0 },
                onSelect = { onSend(Command.SelectSource(listOf(player.id), media.sources[it]), player.subjects, true) },
                placeholder = none,
            )
        }
    SettingsGroup(rows = listOf(row), modifier = modifier)
}

/** Whether the player has inputs to choose from, which [Sources] shows. */
internal val PlayerUiState.hasSources: Boolean
    get() = capabilities.canSelectSource && media?.sources.orEmpty().isNotEmpty()
