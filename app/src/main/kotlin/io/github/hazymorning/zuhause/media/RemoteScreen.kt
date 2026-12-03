package io.github.hazymorning.zuhause.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.selected
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.remote.DpadCard
import io.github.hazymorning.zuhause.design.remote.DpadKey
import io.github.hazymorning.zuhause.design.remote.RemoteKeyButton
import io.github.hazymorning.zuhause.design.remote.Rocker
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
import kotlin.math.roundToInt

/**
 * The remote: the TV it drives under its title, with its room and input and its power; the TVs to choose from when
 * there are several; the D-pad with Back, Home and Menu; volume and channel as rockers beside mute and play; then the
 * TV's inputs. A long press opens edit mode ([edit]), where TVs leave the choice and sources the TV's grid.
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
            RemoteInEditMode(state = state, onPick = onPick, contentPadding = contentPadding, edit = edit)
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
    HeaderList(
        header = {
            TabHeader(
                title = stringResource(R.string.remote_title),
                subtitle = tv?.let { subtitleOf(it) },
                action = tv?.takeIf { it.capabilities.canSwitch && it.media != null }?.let { shown -> { Power(shown, onSend) } },
            )
        },
        contentPadding = contentPadding,
        modifier = Modifier.longPressToEdit(bar.isEditing, bar.onEdit),
    ) {
        if (tv == null) {
            item {
                MessageState(
                    glyph = Glyph.Tv,
                    title = stringResource(R.string.remote_empty_title),
                    message = stringResource(R.string.remote_empty_body),
                )
            }
            return@HeaderList
        }
        if (state.tvs.size > 1) {
            item(key = PICKER) {
                val picked = state.tvs.indexOfFirst { it.id == tv.id }
                Tabs(
                    options = state.tvs.map { it.name },
                    selected = picked,
                    onSelect = { onPick(state.tvs[it].id) },
                    modifier = Modifier.padding(horizontal = Spacing.page),
                )
            }
        }
        tv.remote?.let { remote ->
            item(key = DPAD) {
                DpadCard(
                    onKey = { key -> onSend(Command.PressKey(remote, remoteKeys.getValue(key)), tv.subjects, true) },
                    modifier = Modifier.padding(horizontal = Spacing.page),
                )
            }
        }
        item(key = KEYS) { Keys(tv = tv, onSend = onSend, modifier = Modifier.padding(horizontal = Spacing.page)) }
        item(key = SOURCES) {
            Sources(player = tv, onSend = onSend, modifier = Modifier.padding(horizontal = Spacing.page))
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

// The volume rocker, mute over play, and the channel rocker, as far as the TV offers them; nothing while it is off.
@Composable
private fun Keys(tv: PlayerUiState, onSend: SendCommand, modifier: Modifier) {
    if (tv.isOff) return
    val capabilities = tv.capabilities
    val remote = tv.remote
    val hasVolume = volumeStep(tv, isUp = true) != null
    val hasChannels = remote?.run { keys.containsAll(channelKeys) } == true
    val isMuted = tv.media?.isMuted?.takeIf { capabilities.canMute }
    val canPlay = capabilities.canPlay || capabilities.canPause
    if (!hasVolume && !hasChannels && isMuted == null && !canPlay) return
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(Modifier.weight(1f)) {
            if (hasVolume) {
                Rocker(
                    label = stringResource(R.string.remote_volume_short),
                    value = tv.media?.volume?.let { (it * PERCENT).roundToInt().toString() },
                    upGlyph = Glyph.Plus,
                    downGlyph = Glyph.Minus,
                    upDescription = stringResource(R.string.remote_volume_up),
                    downDescription = stringResource(R.string.remote_volume_down),
                    onUp = { volumeStep(tv, isUp = true)?.let { onSend(it, tv.subjects, true) } },
                    onDown = { volumeStep(tv, isUp = false)?.let { onSend(it, tv.subjects, true) } },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.l),
        ) {
            if (isMuted != null) {
                RemoteKeyButton(
                    glyph = if (isMuted) Glyph.VolumeOff else Glyph.Volume,
                    description = stringResource(if (isMuted) R.string.remote_unmute else R.string.remote_mute),
                    onPress = { onSend(Command.SetMuted(listOf(tv.id), !isMuted), tv.subjects, true) },
                )
            }
            if (canPlay) {
                RemoteKeyButton(
                    glyph = if (tv.isPlaying) Glyph.Pause else Glyph.Play,
                    description = stringResource(if (tv.isPlaying) DesignR.string.control_pause else DesignR.string.control_play),
                    onPress = { onSend(playPause(tv), tv.subjects, true) },
                )
            }
        }
        Box(Modifier.weight(1f)) {
            if (hasChannels && remote != null) {
                Rocker(
                    label = stringResource(R.string.remote_channel_short),
                    upGlyph = Glyph.ChevronUp,
                    downGlyph = Glyph.ChevronDown,
                    upDescription = stringResource(R.string.remote_channel_up),
                    downDescription = stringResource(R.string.remote_channel_down),
                    onUp = { onSend(Command.PressKey(remote, RemoteKey.ChannelUp), tv.subjects, true) },
                    onDown = { onSend(Command.PressKey(remote, RemoteKey.ChannelDown), tv.subjects, true) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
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

private val channelKeys = setOf(RemoteKey.ChannelDown, RemoteKey.ChannelUp)

private const val PERCENT = 100
private const val PICKER = "picker"
private const val DPAD = "dpad"
private const val KEYS = "keys"
private const val SOURCES = "sources"
