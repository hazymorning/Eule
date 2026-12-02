package io.github.hazymorning.zuhause.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.Panel
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.PlayPause
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.remote.DpadCard
import io.github.hazymorning.zuhause.design.remote.DpadKey
import io.github.hazymorning.zuhause.design.share
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RemoteKey

/**
 * The remote (reference phone3): the TV to drive when there are several, its status with mute and power, the D-pad
 * when its keys can be pressed, playback with volume and channel, and its sources. A long press opens edit mode
 * ([edit]), where TVs leave the picker and sources the TV's grid.
 */
@Composable
fun RemoteScreen(
    state: RemoteUiState,
    onBack: () -> Unit,
    onPick: (ControlId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: RemoteEdit = RemoteEdit(),
) {
    Crossfade(targetState = edit.bar.isEditing, animationSpec = Motion.fade(), label = "remote") { isEditing ->
        if (isEditing) {
            RemoteInEditMode(
                state = state,
                onBack = onBack,
                onPick = onPick,
                contentPadding = contentPadding,
                edit = edit,
            )
        } else {
            Driving(
                state = state,
                onBack = onBack,
                onPick = onPick,
                onSend = onSend,
                contentPadding = contentPadding,
                bar = edit.bar,
            )
        }
    }
}

@Composable
private fun Driving(
    state: RemoteUiState,
    onBack: () -> Unit,
    onPick: (ControlId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    bar: EditBar,
) {
    val tv = state.tv
    val subtitle = tv?.let { listOfNotNull(it.name, it.room).joinToString(Formats.SEPARATOR) }
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.remote_title), onBack = onBack, subtitle = subtitle) },
        contentPadding = contentPadding,
        modifier = Modifier.longPressToEdit(bar.isEditing, bar.onEdit),
    ) {
        item {
            if (tv == null) {
                MessageState(
                    glyph = Glyph.Tv,
                    title = stringResource(R.string.remote_empty_title),
                    message = stringResource(R.string.remote_empty_body),
                )
            } else {
                Remote(state = state, tv = tv, onPick = onPick, onSend = onSend)
            }
        }
    }
}

// The remote's cards lie as close as the cards of a grid, as in the reference.
@Composable
private fun Remote(state: RemoteUiState, tv: PlayerUiState, onPick: (ControlId) -> Unit, onSend: SendCommand) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.grid),
    ) {
        if (state.tvs.size > 1) TvPicker(tvs = state.tvs, picked = tv.id, onPick = onPick)
        Status(tv = tv, onSend = onSend)
        tv.remote?.let { remote ->
            DpadCard(
                onKey = { key -> onSend(Command.PressKey(remote, remoteKeys.getValue(key)), tv.subjects, true) },
            )
        }
        Playback(tv = tv, onSend = onSend)
        Sources(player = tv, onSend = onSend)
    }
}

@Composable
private fun TvPicker(tvs: List<PlayerUiState>, picked: ControlId, onPick: (ControlId) -> Unit) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        verticalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        tvs.forEach { tv ->
            val isPicked = tv.id == picked
            Chip(
                text = tv.name,
                onTap = { onPick(tv.id) },
                tone = if (isPicked) ChipTone.Solid else ChipTone.Quiet,
                modifier = Modifier.semantics { selected = isPicked },
            )
        }
    }
}

@Composable
private fun Status(tv: PlayerUiState, onSend: SendCommand) {
    val colours = Zuhause.colours
    val media = tv.media
    Panel {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = tv.name, style = Zuhause.type.name, colour = colours.ink, maxLines = Counts.nameLines)
                Text(
                    text = tv.error?.let { errorText(it) } ?: statusOf(tv),
                    style = Zuhause.type.status,
                    colour =
                    when {
                        tv.error != null -> colours.warning
                        tv.isOff -> colours.inkMuted
                        else -> colours.accent
                    },
                )
            }
            media?.isMuted?.takeIf { tv.capabilities.canMute }?.let { Mute(tv = tv, isMuted = it, onSend = onSend) }
            if (tv.capabilities.canSwitch && media != null) Power(tv = tv, onSend = onSend)
        }
    }
}

@Composable
private fun Mute(tv: PlayerUiState, isMuted: Boolean, onSend: SendCommand) {
    RoundButton(
        glyph = Glyph.VolumeOff,
        description = stringResource(R.string.remote_mute),
        onTap = { onSend(Command.SetMuted(listOf(tv.id), !isMuted), tv.subjects, true) },
        tone = if (isMuted) RoundTone.Soft else RoundTone.Off,
        size = Sizes.transport,
        state = stringResource(R.string.remote_muted).takeIf { isMuted },
    )
}

@Composable
private fun Power(tv: PlayerUiState, onSend: SendCommand) {
    val controls = listOf(tv.id)
    RoundButton(
        glyph = Glyph.Power,
        description = stringResource(if (tv.isOff) R.string.remote_turn_on else R.string.remote_turn_off),
        onTap = { onSend(if (tv.isOff) Command.TurnOn(controls) else Command.TurnOff(controls), tv.subjects, true) },
        tone = if (tv.isOff) RoundTone.Off else RoundTone.Soft,
        size = Sizes.transport,
        isPending = tv.isPending,
    )
}

// "Apple TV · 28 %": the source and the volume, or why there is neither.
@Composable
private fun statusOf(tv: PlayerUiState): String {
    val media = tv.media
    val volume = media?.volume?.let { Formats.share(it, LocalConfiguration.current.locales[0]) }
    val parts = listOfNotNull(media?.source, volume)
    return if (tv.isOff || parts.isEmpty()) titleOf(tv) else parts.joinToString(Formats.SEPARATOR)
}

@Composable
private fun Playback(tv: PlayerUiState, onSend: SendCommand) {
    val capabilities = tv.capabilities
    val hasVolume = capabilities.canSetVolume && tv.media?.volume != null
    val hasChannels = tv.remote?.run { keys.containsAll(channelKeys.values) } == true
    val hasControls = hasVolume || hasChannels
    if (tv.isOff || !hasControls) return
    Panel {
        if (hasVolume) {
            SliderRow(
                level = rememberVolume(tv, onSend),
                description = stringResource(R.string.player_volume),
                isProtected = true,
                content =
                if (capabilities.canPlay || capabilities.canPause) {
                    {
                        PlayPause(
                            isPlaying = tv.isPlaying,
                            onPlayPause = { onSend(playPause(tv), tv.subjects, true) },
                            isPending = tv.isPending,
                        )
                    }
                } else {
                    null
                },
            )
        }
        if (hasChannels) Channels(tv = tv, onSend = onSend)
    }
}

@Composable
private fun Channels(tv: PlayerUiState, onSend: SendCommand) {
    val remote = tv.remote ?: return
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
        Text(
            text = stringResource(R.string.remote_channel),
            style = Zuhause.type.value,
            colour = Zuhause.colours.ink,
            modifier = Modifier.weight(1f),
        )
        channelKeys.forEach { (glyph, key) ->
            RoundButton(
                glyph = glyph,
                description =
                stringResource(
                    if (key == RemoteKey.ChannelUp) R.string.remote_channel_up else R.string.remote_channel_down,
                ),
                onTap = { onSend(Command.PressKey(remote, key), tv.subjects, true) },
                size = Sizes.transport,
            )
        }
    }
}

private val remoteKeys =
    mapOf(
        DpadKey.Up to RemoteKey.Up,
        DpadKey.Down to RemoteKey.Down,
        DpadKey.Left to RemoteKey.Left,
        DpadKey.Right to RemoteKey.Right,
        DpadKey.Ok to RemoteKey.Select,
        DpadKey.Back to RemoteKey.Back,
        DpadKey.Home to RemoteKey.Home,
        DpadKey.Menu to RemoteKey.Menu,
    )

private val channelKeys = mapOf(Glyph.ChevronDown to RemoteKey.ChannelDown, Glyph.ChevronUp to RemoteKey.ChannelUp)
