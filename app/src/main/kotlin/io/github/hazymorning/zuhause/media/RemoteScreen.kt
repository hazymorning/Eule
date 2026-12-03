package io.github.hazymorning.zuhause.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderColumn
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.remote.DpadCard
import io.github.hazymorning.zuhause.design.remote.DpadKey
import io.github.hazymorning.zuhause.design.remote.RemoteKeyButton
import io.github.hazymorning.zuhause.design.remote.RemotePill
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RemoteKey

/**
 * The remote: the TV it drives under its title, with its room and input and, at the title's height, its power; the
 * TVs to choose from when there are several and the TV's inputs; and at the foot, in reach of the thumb above the
 * dock, the D-pad with Back, Home and Menu, then volume beside mute and the channel beside play. A long press opens
 * edit mode ([edit]), where a tap on a TV or a source opens its sheet, which can hide it on the remote.
 */
@Composable
fun RemoteScreen(
    state: RemoteUiState,
    onPick: (ControlId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: RemoteEdit = RemoteEdit(),
) {
    Crossfade(targetState = edit.bar.isEditing, animationSpec = Motion.fade(), label = "remote") { isEditing ->
        if (isEditing) {
            RemoteInEditMode(state = state, contentPadding = contentPadding, edit = edit)
        } else {
            Driving(state = state, onPick = onPick, onSend = onSend, contentPadding = contentPadding, bar = edit.bar)
        }
    }
}

@Composable
private fun Driving(
    state: RemoteUiState,
    onPick: (ControlId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    bar: EditBar,
) {
    val tv = state.tv
    val switchable = tv?.takeIf { it.capabilities.canSwitch && it.media != null }
    HeaderColumn(
        header = {
            TabHeader(
                title = stringResource(R.string.remote_title),
                subtitle = tv?.let { subtitleOf(it) },
                action = switchable?.let { shown -> { Power(shown, onSend) } },
            )
        },
        contentPadding = contentPadding,
        modifier = Modifier.longPressToEdit(bar.isEditing, bar.onEdit),
    ) {
        if (tv == null) {
            MessageState(
                glyph = Glyph.Tv,
                title = stringResource(R.string.remote_empty_title),
                message = stringResource(R.string.remote_empty_body),
            )
        } else {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.section),
            ) {
                if (state.tvs.size > 1) {
                    val picked = state.tvs.indexOfFirst { it.id == tv.id }
                    Tabs(
                        options = state.tvs.map { it.name },
                        selected = picked,
                        onSelect = { onPick(state.tvs[it].id) },
                    )
                }
                Sources(player = tv, onSend = onSend)
            }
            // What the thumb reaches for stands at the foot, right above the dock, however little lies above it.
            Spacer(Modifier.height(Spacing.section))
            Spacer(Modifier.weight(1f))
            Column(
                modifier = Modifier.padding(horizontal = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.section),
            ) {
                tv.remote?.let { remote ->
                    DpadCard(onKey = { onSend(Command.PressKey(remote, remoteKeys.getValue(it)), tv.subjects, true) })
                }
                Keys(tv = tv, onSend = onSend)
            }
        }
    }
}

// "Living room · HDMI 1": where the TV is and what it shows, "Standby" while it is off, or why it cannot be reached.
@Composable
private fun subtitleOf(tv: PlayerUiState): String {
    val doing =
        when {
            tv.error != null -> errorText(checkNotNull(tv.error))
            tv.isOff -> stringResource(R.string.remote_standby)
            else -> tv.media?.source ?: titleOf(tv)
        }
    return listOfNotNull(tv.room ?: tv.name, doing).joinToString(Formats.SEPARATOR)
}

@Composable
private fun Power(tv: PlayerUiState, onSend: SendCommand) {
    val controls = listOf(tv.id)
    RoundButton(
        glyph = Glyph.Power,
        description = stringResource(if (tv.isOff) R.string.remote_turn_on else R.string.remote_turn_off),
        onTap = { onSend(if (tv.isOff) Command.TurnOn(controls) else Command.TurnOff(controls), tv.subjects, true) },
        tone = if (tv.isOff) RoundTone.Quiet else RoundTone.On,
        size = Sizes.button,
        isPending = tv.isPending,
    )
}

// Volume beside mute, then the channel beside play, each a pill with its round key at its end, as far as the TV
// offers them; nothing while it is off.
@Composable
private fun Keys(tv: PlayerUiState, onSend: SendCommand) {
    if (tv.isOff) return
    val capabilities = tv.capabilities
    val remote = tv.remote
    val hasVolume = volumeStep(tv, isUp = true) != null
    val hasChannels = remote?.run { keys.containsAll(channelKeys) } == true
    val isMuted = tv.media?.isMuted?.takeIf { capabilities.canMute }
    val canPlay = capabilities.canPlay || capabilities.canPause
    val locale = LocalConfiguration.current.locales[0]
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
        KeyRow(
            pill =
            if (hasVolume) {
                { modifier ->
                    RemotePill(
                        label = stringResource(R.string.player_volume),
                        value = tv.media?.volume?.let { Formats.percentage(percentOf(it.toFloat()), locale) },
                        downGlyph = Glyph.Minus,
                        upGlyph = Glyph.Plus,
                        downDescription = stringResource(R.string.remote_volume_down),
                        upDescription = stringResource(R.string.remote_volume_up),
                        onDown = { volumeStep(tv, isUp = false)?.let { onSend(it, tv.subjects, true) } },
                        onUp = { volumeStep(tv, isUp = true)?.let { onSend(it, tv.subjects, true) } },
                        modifier = modifier,
                    )
                }
            } else {
                null
            },
            key =
            isMuted?.let { muted ->
                {
                    RemoteKeyButton(
                        glyph = if (muted) Glyph.VolumeOff else Glyph.Volume,
                        description = stringResource(if (muted) R.string.remote_unmute else R.string.remote_mute),
                        onPress = { onSend(Command.SetMuted(listOf(tv.id), !muted), tv.subjects, true) },
                        isOn = muted,
                    )
                }
            },
        )
        KeyRow(
            pill =
            if (hasChannels && remote != null) {
                { modifier ->
                    RemotePill(
                        label = stringResource(R.string.remote_channel),
                        downGlyph = Glyph.ChevronDown,
                        upGlyph = Glyph.ChevronUp,
                        downDescription = stringResource(R.string.remote_channel_down),
                        upDescription = stringResource(R.string.remote_channel_up),
                        onDown = { onSend(Command.PressKey(remote, RemoteKey.ChannelDown), tv.subjects, true) },
                        onUp = { onSend(Command.PressKey(remote, RemoteKey.ChannelUp), tv.subjects, true) },
                        modifier = modifier,
                    )
                }
            } else {
                null
            },
            key =
            if (canPlay) {
                {
                    RemoteKeyButton(
                        glyph = if (tv.isPlaying) Glyph.Pause else Glyph.Play,
                        description =
                        stringResource(if (tv.isPlaying) DesignR.string.control_pause else DesignR.string.control_play),
                        onPress = { onSend(playPause(tv), tv.subjects, true) },
                        isOn = tv.isPlaying,
                    )
                }
            } else {
                null
            },
        )
    }
}

// A pill across the row with its round key at its end; a key without its pill stands at the end alone.
@Composable
private fun KeyRow(pill: (@Composable (Modifier) -> Unit)?, key: (@Composable () -> Unit)?) {
    if (pill == null && key == null) return
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m, Alignment.End),
    ) {
        pill?.invoke(Modifier.weight(1f))
        key?.invoke()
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

private val channelKeys = setOf(RemoteKey.ChannelDown, RemoteKey.ChannelUp)
