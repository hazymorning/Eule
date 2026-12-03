package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.sheet.Pin
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * A TV's sheet, one surface without tabs: what it plays with previous, play or pause and next and its protected
 * volume, then the sources to choose from. A speaker has none: it opens in Music, with its group.
 */
@Composable
fun PlayerSheet(player: PlayerUiState, onSend: SendCommand, onClose: () -> Unit, pin: Pin? = null) {
    Sheet(title = player.name, subtitle = player.room, onDismiss = onClose, pin = pin) {
        PlayerDetails(player = player, onSend = onSend)
    }
}

/** What [PlayerSheet] holds. While it shows, the phone's volume keys turn the player's volume. */
@Composable
internal fun PlayerDetails(player: PlayerUiState, onSend: SendCommand) {
    val canSetVolume = player.capabilities.canSetVolume && player.media?.volume != null
    val volume = rememberVolume(player, onSend).takeIf { canSetVolume }
    VolumeKeysTo(volumeKeysOf(player, onSend))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Playback(player = player, onSend = onSend, volume = volume)
        Sources(player = player, onSend = onSend)
    }
}
