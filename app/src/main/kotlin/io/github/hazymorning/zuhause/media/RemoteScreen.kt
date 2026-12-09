package io.github.hazymorning.zuhause.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R as DesignR
import io.github.hazymorning.zuhause.design.card.Carousel
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.SourceTile
import io.github.hazymorning.zuhause.design.card.grownWidth
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.card.tileAspect
import io.github.hazymorning.zuhause.design.control.Dropdown
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.remote.DpadCard
import io.github.hazymorning.zuhause.design.remote.DpadKey
import io.github.hazymorning.zuhause.design.remote.RemoteKeyButton
import io.github.hazymorning.zuhause.design.remote.Rocker
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RemoteKey

/**
 * The remote, laid out on the page's four half columns as a remote in the hand is: the TV it drives under its title,
 * with its room and input and, at the title's height, its power; the TVs to choose from when there are several; then
 * its keys, the volume's rocker at the start and the channel's at the end with mute, play, Back and Home between them,
 * two to a row; under them the D-pad in the middle; then the TV's inputs and apps, each on a tile, in a row that
 * scrolls sideways. A finger that holds an arrow, the volume or the channel repeats it. Where it [closes], a pull
 * down past its top goes back, as the back gesture does. In edit mode ([edit]) the TVs and their sources are listed,
 * to take them off the remote.
 */
@Composable
fun RemoteScreen(
    state: RemoteUiState,
    onPick: (ControlId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: RemoteEdit = RemoteEdit(),
    closes: Boolean = false,
) {
    Crossfade(targetState = edit.isEditing, animationSpec = Motion.fade(), label = "remote") { isEditing ->
        if (isEditing) {
            RemoteInEditMode(state = state, contentPadding = contentPadding, edit = edit)
        } else {
            Driving(state = state, onPick = onPick, onSend = onSend, contentPadding = contentPadding, closes = closes)
        }
    }
}

@Composable
private fun Driving(
    state: RemoteUiState,
    onPick: (ControlId) -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    closes: Boolean,
) {
    val tv = state.tv
    val switchable = tv?.takeIf { it.capabilities.canSwitch && it.media != null }
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val columns = pageColumns(maxWidth)
        TitledList(
            title = stringResource(R.string.remote_title),
            subtitle = tv?.let { subtitleOf(it) },
            action = switchable?.let { shown -> { Power(shown, onSend) } },
            contentPadding = contentPadding,
            closes = closes,
        ) {
            if (tv == null) {
                item {
                    MessageState(
                        glyph = Glyph.Tv,
                        title = stringResource(R.string.remote_empty_title),
                        message = stringResource(R.string.remote_empty_body),
                        modifier = Modifier.padding(vertical = Spacing.section),
                    )
                }
                return@TitledList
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
            if (tv.hasKeys) item(key = KEYS) { Keys(tv = tv, columns = columns, onSend = onSend, modifier = page) }
            tv.remote?.let { remote ->
                item(key = DPAD) {
                    // The ring keeps a little more air than the keys do among themselves, as on a remote in the hand.
                    DpadCard(
                        onKey = { key, isRepeat ->
                            onSend(Command.PressKey(remote, dpadKeys.getValue(key)), tv.subjects, !isRepeat)
                        },
                        modifier = page.padding(vertical = Spacing.related),
                    )
                }
            }
            if (tv.hasSources) item(key = SOURCES) { SourceRow(tv = tv, columns = columns, onSend = onSend) }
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
            else -> tv.media?.showing ?: titleOf(tv)
        }
    return listOfNotNull(tv.room ?: tv.name, doing).joinToString(Formats.SEPARATOR)
}

@Composable
private fun Power(tv: PlayerUiState, onSend: SendCommand) {
    val controls = listOf(tv.id)
    RoundButton(
        glyph = Glyph.Power,
        description = stringResource(if (tv.isOff) R.string.turn_on else R.string.turn_off),
        onTap = { onSend(if (tv.isOff) Command.TurnOn(controls) else Command.TurnOff(controls), tv.subjects, true) },
        tone = if (tv.isOff) RoundTone.Off else RoundTone.On,
        size = Sizes.headerButton,
        isPending = tv.isPending,
    )
}

// The remote's keys on the page's four half columns: the volume's rocker at the start and the channel's at the end,
// each half a column wide and two keys tall, and between them mute, play, Back and Home, two to a row, as far as the
// TV offers them, through its player or else its remote's keys, whether it is on or not. A key is a tile's shape, half
// a column wide. The keys between fill what the rockers leave, so that the block is whole whatever the TV offers: they
// are wider where a rocker is missing, and as tall as the rockers where they are a single row.
@Composable
private fun Keys(tv: PlayerUiState, columns: Columns, onSend: SendCommand, modifier: Modifier) {
    val remote = tv.remote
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
    val key = columns.half / tileAspect(columns)
    val cell = Modifier.width(columns.half).fillMaxHeight()
    Row(
        modifier = modifier.fillMaxWidth().height(key * 2 + Spacing.item),
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        if (tv.hasVolume) {
            Box(modifier = cell) {
                Rocker(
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
        Column(
            modifier = Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            val between = keysBetween(tv = tv, onSend = onSend, press = { pressed -> press(pressed, false) })
            between.chunked(KEYS_A_ROW).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                ) {
                    row.forEach { shown ->
                        RemoteKeyButton(
                            glyph = shown.glyph,
                            description = shown.description,
                            onPress = shown.onPress,
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                            isOn = shown.isOn,
                        )
                    }
                }
            }
        }
        if (remote != null && tv.hasChannels) {
            Box(modifier = cell) {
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

// A key between the rockers: its sign, what it does for TalkBack, whether what it stands for is on, and its press.
private class KeyBetween(val glyph: Glyph, val description: String, val isOn: Boolean = false, val onPress: () -> Unit)

// The keys between the rockers, in their order: mute and play, as far as the TV or its remote offers them, then Back
// and Home, which its remote sends.
@Composable
private fun keysBetween(tv: PlayerUiState, onSend: SendCommand, press: (RemoteKey) -> Unit): List<KeyBetween> {
    val isMuted = tv.mutedKey
    val mute =
        isMuted?.let { muted ->
            KeyBetween(
                glyph = if (muted) Glyph.VolumeOff else Glyph.Volume,
                description = stringResource(if (muted) R.string.remote_unmute else R.string.remote_mute),
                isOn = muted,
            ) {
                if (tv.capabilities.canMute) {
                    onSend(Command.SetMuted(listOf(tv.id), !muted), tv.subjects, true)
                } else {
                    press(RemoteKey.Mute)
                }
            }
        }
    val play =
        KeyBetween(
            glyph = if (tv.isPlaying) Glyph.Pause else Glyph.Play,
            description =
            stringResource(if (tv.isPlaying) DesignR.string.control_pause else DesignR.string.control_play),
            isOn = tv.isPlaying,
        ) {
            if (tv.capabilities.canPlay || tv.capabilities.canPause) {
                onSend(playPause(tv), tv.subjects, true)
            } else {
                press(RemoteKey.PlayPause)
            }
        }
    val sent =
        tv.remote?.let { remote ->
            val send = { key: RemoteKey -> onSend(Command.PressKey(remote, key), tv.subjects, true) }
            listOf(
                KeyBetween(Glyph.Back, stringResource(DesignR.string.dpad_back)) { send(RemoteKey.Back) },
                KeyBetween(Glyph.Home, stringResource(DesignR.string.dpad_home)) { send(RemoteKey.Home) },
            )
        }
    return listOfNotNull(mute, play.takeIf { tv.canPlay }) + sent.orEmpty()
}

// The TV's inputs and apps under their title, each on a tile as large as a key, and wider as its name grows with the
// font ([grownWidth]), in a row that scrolls sideways; the one the TV shows now stands out as what is on does.
@Composable
private fun SourceRow(tv: PlayerUiState, columns: Columns, onSend: SendCommand) {
    val media = tv.media ?: return
    val width = columns.grownWidth(columns.half)
    val tile = Modifier.width(width).heightIn(min = columns.half / tileAspect(columns))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
        SectionHeader(
            title = stringResource(R.string.remote_sources),
            modifier = Modifier.padding(horizontal = Spacing.page),
        )
        Carousel(itemWidth = width) {
            media.sources.forEach { source ->
                SourceTile(
                    name = source,
                    isSelected = source == media.source,
                    onTap = { onSend(Command.SelectSource(listOf(tv.id), source), tv.subjects, true) },
                    modifier = tile,
                )
            }
        }
    }
}

// Whether the TV offers any of the keys beside the D-pad, through its player or its remote, on or off.
private val PlayerUiState.hasKeys: Boolean
    get() = hasVolume || hasChannels || mutedKey != null || canPlay || remote != null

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

private val dpadKeys =
    mapOf(
        DpadKey.Up to RemoteKey.Up,
        DpadKey.Down to RemoteKey.Down,
        DpadKey.Left to RemoteKey.Left,
        DpadKey.Right to RemoteKey.Right,
        DpadKey.Ok to RemoteKey.Select,
    )

private val channelKeys = setOf(RemoteKey.ChannelDown, RemoteKey.ChannelUp)
private val volumeKeys = setOf(RemoteKey.VolumeDown, RemoteKey.VolumeUp)

private const val PICKER = "picker"
private const val DPAD = "dpad"
private const val KEYS = "keys"
private const val SOURCES = "sources"

// Two TVs side by side as tabs; more of them, whose names run long, in a menu.
private const val MOST_TABS = 2

// The keys between the rockers stand two to a row, on the two half columns the rockers leave.
private const val KEYS_A_ROW = 2
