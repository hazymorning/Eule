package io.github.hazymorning.zuhause.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Dropdown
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
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RemoteKey

/**
 * The remote: the TV it drives under its title, with its room and input and, at the title's height, its power; the
 * TVs to choose from when there are several; volume and channel as rockers on either side of mute and play, on or off;
 * under them the D-pad, with Back at the far left and Home at the far right; then the TV's inputs. A finger that holds an arrow, the
 * volume or the channel repeats it. In edit mode ([edit]), opened on Home, a tap on a TV or a source opens its sheet,
 * which can hide it on the remote.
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
    HeaderList(
        header = {
            TabHeader(
                title = stringResource(R.string.remote_title),
                subtitle = tv?.let { subtitleOf(it) },
                action = switchable?.let { shown -> { Power(shown, onSend) } },
            )
        },
        contentPadding = contentPadding,
    ) {
        if (tv == null) {
            item {
                MessageState(
                    glyph = Glyph.Tv,
                    title = stringResource(R.string.remote_empty_title),
                    message = stringResource(R.string.remote_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.xxxl),
                )
            }
            return@HeaderList
        }
        val page = Modifier.padding(horizontal = Spacing.page)
        if (state.tvs.size > 1) {
            item(key = PICKER) {
                val picked = state.tvs.indexOfFirst { it.id == tv.id }
                val names = state.tvs.map { it.name }
                val pick = { index: Int -> onPick(state.tvs[index].id) }
                if (state.tvs.size > MOST_TABS) {
                    Dropdown(
                        options = names,
                        selected = picked,
                        onSelect = pick,
                        label = stringResource(R.string.remote_tv),
                        modifier = page,
                    )
                } else {
                    Tabs(options = names, selected = picked, onSelect = pick, modifier = page)
                }
            }
        }
        if (tv.hasKeys) item(key = KEYS) { Keys(tv = tv, onSend = onSend, modifier = page) }
        tv.remote?.let { remote ->
            item(key = DPAD) {
                DpadCard(
                    onKey = { key, isRepeat ->
                        onSend(Command.PressKey(remote, remoteKeys.getValue(key)), tv.subjects, !isRepeat)
                    },
                    modifier = page,
                )
            }
        }
        if (tv.hasSources) item(key = SOURCES) { Sources(player = tv, onSend = onSend, modifier = page) }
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
        size = Sizes.headerButton,
        isPending = tv.isPending,
    )
}

// Volume and channel as rockers, on either side of mute above play, as far as the TV offers them, through its player
// or else its remote's keys, whether it is on or not, as a remote in the hand has them. A rocker's place stays empty
// without it, so that the keys between stay in the middle.
@Composable
private fun Keys(tv: PlayerUiState, onSend: SendCommand, modifier: Modifier) {
    val remote = tv.remote
    val isMuted = tv.mutedKey
    val press = { key: RemoteKey, isRepeat: Boolean ->
        remote?.takeIf { key in it.keys }?.let { onSend(Command.PressKey(it, key), tv.subjects, !isRepeat) }
    }
    val volume = { isUp: Boolean, isRepeat: Boolean ->
        val step = volumeStep(tv, isUp)
        if (step != null) {
            onSend(step, tv.subjects, !isRepeat)
        } else {
            press(if (isUp) RemoteKey.VolumeUp else RemoteKey.VolumeDown, isRepeat)
        }
    }
    val locale = LocalConfiguration.current.locales[0]
    // The rockers stand as tall as each other, the taller one's label setting the height of both.
    Row(
        modifier = modifier.fillMaxWidth().height(IntrinsicSize.Min),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (tv.hasVolume) {
                Rocker(
                    label = stringResource(R.string.remote_volume_short),
                    name = stringResource(R.string.player_volume),
                    value = tv.media?.volume?.let { Formats.percentage(percentOf(it.toFloat()), locale) },
                    upGlyph = Glyph.Plus,
                    downGlyph = Glyph.Minus,
                    upDescription = stringResource(R.string.remote_volume_up),
                    downDescription = stringResource(R.string.remote_volume_down),
                    onUp = { isRepeat -> volume(true, isRepeat) },
                    onDown = { isRepeat -> volume(false, isRepeat) },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
        // Mute level with the rockers' upper keys and play with their lower ones; one of them alone in the middle.
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = if (isMuted != null && tv.canPlay) Arrangement.SpaceBetween else Arrangement.Center,
        ) {
            if (isMuted != null) {
                RemoteKeyButton(
                    glyph = if (isMuted) Glyph.VolumeOff else Glyph.Volume,
                    description = stringResource(if (isMuted) R.string.remote_unmute else R.string.remote_mute),
                    onPress = {
                        if (tv.capabilities.canMute) {
                            onSend(Command.SetMuted(listOf(tv.id), !isMuted), tv.subjects, true)
                        } else {
                            press(RemoteKey.Mute, false)
                        }
                    },
                    isOn = isMuted,
                )
            }
            if (tv.canPlay) {
                RemoteKeyButton(
                    glyph = if (tv.isPlaying) Glyph.Pause else Glyph.Play,
                    description =
                    stringResource(if (tv.isPlaying) DesignR.string.control_pause else DesignR.string.control_play),
                    onPress = {
                        if (tv.capabilities.canPlay || tv.capabilities.canPause) {
                            onSend(playPause(tv), tv.subjects, true)
                        } else {
                            press(RemoteKey.PlayPause, false)
                        }
                    },
                    isOn = tv.isPlaying,
                )
            }
        }
        Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
            if (remote != null && tv.hasChannels) {
                Rocker(
                    label = stringResource(R.string.remote_channel_short),
                    name = stringResource(R.string.remote_channel),
                    upGlyph = Glyph.ChevronUp,
                    downGlyph = Glyph.ChevronDown,
                    upDescription = stringResource(R.string.remote_channel_up),
                    downDescription = stringResource(R.string.remote_channel_down),
                    onUp = { isRepeat ->
                        onSend(Command.PressKey(remote, RemoteKey.ChannelUp), tv.subjects, !isRepeat)
                    },
                    onDown = { isRepeat ->
                        onSend(Command.PressKey(remote, RemoteKey.ChannelDown), tv.subjects, !isRepeat)
                    },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }
    }
}

// Whether the TV offers any of the keys beside the D-pad, through its player or its remote, on or off.
private val PlayerUiState.hasKeys: Boolean
    get() = hasVolume || hasChannels || mutedKey != null || canPlay

private val PlayerUiState.hasVolume: Boolean
    get() = capabilities.canStepVolume || capabilities.canSetVolume || hasRemoteKeys(volumeKeys)

private val PlayerUiState.hasChannels: Boolean get() = hasRemoteKeys(channelKeys)

// Whether the sound is off, for the mute key, as far as the TV says; null where neither it nor its remote can mute.
private val PlayerUiState.mutedKey: Boolean?
    get() =
        when {
            capabilities.canMute -> media?.isMuted == true
            hasRemoteKeys(setOf(RemoteKey.Mute)) -> false
            else -> null
        }

private val PlayerUiState.canPlay: Boolean
    get() = capabilities.canPlay || capabilities.canPause || hasRemoteKeys(setOf(RemoteKey.PlayPause))

private fun PlayerUiState.hasRemoteKeys(keys: Set<RemoteKey>): Boolean = remote?.keys?.containsAll(keys) == true

private val remoteKeys =
    mapOf(
        DpadKey.Up to RemoteKey.Up,
        DpadKey.Down to RemoteKey.Down,
        DpadKey.Left to RemoteKey.Left,
        DpadKey.Right to RemoteKey.Right,
        DpadKey.Ok to RemoteKey.Select,
        DpadKey.Back to RemoteKey.Back,
        DpadKey.Home to RemoteKey.Home,
    )

private val channelKeys = setOf(RemoteKey.ChannelDown, RemoteKey.ChannelUp)
private val volumeKeys = setOf(RemoteKey.VolumeDown, RemoteKey.VolumeUp)

private const val PICKER = "picker"
private const val DPAD = "dpad"
private const val KEYS = "keys"
private const val SOURCES = "sources"

// Two TVs side by side as tabs; more of them, whose names run long, in a menu.
private const val MOST_TABS = 2
