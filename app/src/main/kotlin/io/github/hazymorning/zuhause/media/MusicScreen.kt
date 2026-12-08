package io.github.hazymorning.zuhause.media

import android.icu.text.ListFormatter
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.SliderLevel
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaKey
import io.github.hazymorning.zuhause.design.media.PlayerCover
import io.github.hazymorning.zuhause.design.media.PlayerProgress
import io.github.hazymorning.zuhause.design.media.PlayerRow
import io.github.hazymorning.zuhause.design.media.PlayerTransport
import io.github.hazymorning.zuhause.design.media.playerWash
import io.github.hazymorning.zuhause.design.navigation.PulledPage
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.elapsedAt
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Music: a player that fills the screen for the music on top, the one of the speaker Music was opened on or else the
 * first in its order. Its cover stands large at the head, under it what plays and who by, how far it has come,
 * previous, play or pause and next, and one protected volume for all its speakers, which the phone's volume keys turn
 * too. The page is tinted softly by the colour the cover is about, and its accent, as of play, is that colour's.
 * Everything else is one key away, in one sheet: the speakers that play the music and those that could, its source,
 * the other music in the house and the speakers that are silent. While nothing plays, Music lists its speakers, each a
 * quiet row with play where it can start; a tap opens its sheet. A pull down past its top closes it, as Back does
 * ([onClose]). In edit mode ([edit]) the speakers are listed one by one, to move and to take out of Music.
 */
@Composable
fun MusicScreen(
    state: MusicUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: MusicEdit = MusicEdit(),
    onClose: (() -> Unit)? = null,
) {
    Crossfade(targetState = edit.isEditing, animationSpec = Motion.fade(), label = "music") { isEditing ->
        if (isEditing) {
            MusicInEditMode(
                state = state,
                onSend = onSend,
                contentPadding = contentPadding,
                edit = edit,
            )
        } else {
            Playing(state = state, onSend = onSend, contentPadding = contentPadding, onClose = onClose)
        }
    }
}

// The player of the music on top, or, while nothing plays, the speakers; the one fades into the other.
@Composable
private fun Playing(state: MusicUiState, onSend: SendCommand, contentPadding: PaddingValues, onClose: (() -> Unit)?) {
    val sheets = LocalSheets.current
    Crossfade(targetState = state.streams.isEmpty(), animationSpec = Motion.fade(), label = "playing") { isSilent ->
        val group = state.streams.firstOrNull()
        if (isSilent || group == null) {
            Silent(
                state = state,
                onSend = onSend,
                contentPadding = contentPadding,
                onOpen = sheets::open,
                onClose = onClose,
            )
        } else {
            PulledPage(onClose = onClose) {
                Player(group = group, onSend = onSend, contentPadding = contentPadding, onOpen = sheets::open)
            }
        }
    }
}

// The music of [group] as a player that fills the screen, in the accent of its cover on a page tinted by it: one
// column ([PlayerColumn]) of its cover, what plays with how far it has come, the transport, and the volume over the key
// to everything else, every part on the column's two edges and at fixed distances, whatever of them a player has.
@Composable
private fun Player(
    group: SpeakerGroupUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    onOpen: (SheetKey) -> Unit,
) {
    val leader = group.leader
    val volume = key(leader.id) { rememberGroupVolume(group, onSend) }
    // The keys turn the music the player shows.
    VolumeKeysTo(volumeKeysOf(group, volume, onSend))
    val cover = rememberCover(leader.media?.picture)
    val seed = cover?.colour
    ZuhauseTheme(accent = seed?.let(Accent::Own) ?: Zuhause.accent) {
        BoxWithConstraints(Modifier.fillMaxSize().playerWash(seed)) {
            val above = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Spacing.page
            val below = contentPadding.calculateBottomPadding() + Spacing.page
            val room = maxHeight - above - below
            // Unsaved, so that the player starts at its top each time the tab shows, as every tab does.
            val scroll = remember { ScrollState(initial = 0) }
            Box(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(top = above, bottom = below),
            ) {
                val place = placeOf(group)
                PlayerColumn(room = room) {
                    PlayerCover(cover = cover?.image, glyph = if (leader.isTv) Glyph.Tv else Glyph.Music)
                    NowPlaying(leader = leader, place = place)
                    Keys(leader = leader, onSend = onSend)
                    Sound(group = group, volume = volume, place = place, onOpen = onOpen)
                }
            }
        }
    }
}

// The player's column in [room], the height between the status bar and the dock: its four parts, the cover first,
// then what plays, the transport and the sound, at fixed distances, so that a player without a time or a volume, as a
// TV's app, leaves no hole where they would be. The cover is square and takes the height the other parts leave, as wide
// as the page between its margins at most; where it is narrower, the whole column narrows with it, so that every part
// keeps the cover's two edges. What room is left over lies evenly above and below the column; where even a cover of
// [LEAST_COVER] of the page leaves too little, the column runs on and the page scrolls.
@Composable
private fun PlayerColumn(room: Dp, content: @Composable () -> Unit) {
    Layout(content = content, modifier = Modifier.fillMaxWidth()) { measurables, constraints ->
        val (cover, words, keys, sound) = measurables
        val page = constraints.maxWidth - Spacing.page.roundToPx() * 2
        val gaps = listOf(Spacing.group, Spacing.section, Spacing.section).map { it.roundToPx() }
        val parts = listOf(words, keys, sound)
        val stack = parts.sumOf { it.minIntrinsicHeight(page) } + gaps.sum()
        val side = (room.roundToPx() - stack).coerceIn((page * LEAST_COVER).roundToInt(), page)
        val placed = listOf(cover.measure(Constraints.fixed(side, side))) +
            parts.map { it.measure(Constraints.fixedWidth(side)) }
        val total = placed.sumOf { it.height } + gaps.sum()
        val height = maxOf(total, room.roundToPx())
        layout(constraints.maxWidth, height) {
            val x = (constraints.maxWidth - side) / 2
            var y = (height - total) / 2
            placed.forEachIndexed { index, part ->
                part.place(x, y)
                y += part.height + gaps.getOrElse(index) { 0 }
            }
        }
    }
}

// What plays, and under it how far it has come; [place] is where it plays, which the key under the player names.
@Composable
private fun NowPlaying(leader: PlayerUiState, place: String) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        Titles(leader = leader, place = place)
        leader.media?.let { Progress(media = it, isPlaying = leader.isPlaying) }
    }
}

// Play or pause in the cover's accent, between the steps back and on where the player takes them: a track back and on,
// or a TV's arrows.
@Composable
private fun Keys(leader: PlayerUiState, onSend: SendCommand) {
    PlayerTransport(
        isPlaying = leader.isPlaying,
        onPlayPause = { onSend(playPause(leader), leader.subjects, true) },
        onPrevious = previousOf(leader, onSend),
        onNext = nextOf(leader, onSend),
        steps = stepsOf(leader),
        isPending = leader.isPending,
    )
}

// The volume of all the music's speakers, and centred under it, a part's distance apart, the key to everything else,
// which says where the music plays ([place]), marked as a group, a TV or a speaker.
@Composable
private fun Sound(group: SpeakerGroupUiState, volume: SliderLevel?, place: String, onOpen: (SheetKey) -> Unit) {
    val leader = group.leader
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.section)) {
        if (volume != null) {
            LabelledSlider(
                label = stringResource(if (group.isGroup) R.string.player_group_volume else R.string.player_volume),
                level = volume,
                isActive = leader.isPlaying,
            )
        }
        MediaKey(
            glyph =
            when {
                group.isGroup -> Glyph.Link
                leader.isTv -> Glyph.Tv
                else -> Glyph.Speaker
            },
            text = place,
            onTap = { onOpen(SheetKey.Speakers(leader.id)) },
            description = stringResource(R.string.music_more_key, place),
        )
    }
}

// What plays, as large as a sheet's title, over who it is by, or in that line why the player fails; where what plays
// names no one, as a TV's app, the line names the player, unless the key under the player already does ([place]).
@Composable
private fun Titles(leader: PlayerUiState, place: String) {
    val colours = Zuhause.colours
    val title = titleOf(leader)
    val detail =
        leader.error?.let { errorText(it) }
            ?: leader.media?.artist?.takeIf { leader.isActive && it.isNotBlank() }
            ?: leader.name.takeIf { it != title && it != place }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
        Text(
            text = title,
            style = Zuhause.type.headline,
            colour = colours.textPrimary,
            maxLines = Counts.nameLines,
            modifier = Modifier.semantics { heading() },
        )
        if (detail != null) {
            Text(
                text = detail,
                style = Zuhause.type.body,
                colour = if (leader.error != null) colours.warning else colours.textSecondary,
                maxLines = Counts.nameLines,
            )
        }
    }
}

// How far what plays has come, where the player tells how long it is and where it stands; it moves on by the second
// while it plays.
@Composable
private fun Progress(media: ControlState.Media, isPlaying: Boolean) {
    val duration = media.duration?.takeIf { it > 0 } ?: return
    val now = rememberSecond(isTicking = isPlaying)
    val elapsed = media.elapsedAt(now)?.coerceIn(0.0, duration) ?: return
    val gone = Formats.playTime(elapsed)
    val whole = Formats.playTime(duration)
    PlayerProgress(
        fraction = (elapsed / duration).toFloat(),
        elapsed = gone,
        total = whole,
        description = stringResource(R.string.player_progress, gone, whole),
    )
}

// The time now, in epoch milliseconds, which moves on by the second while [isTicking] and the screen is in front.
@Composable
private fun rememberSecond(isTicking: Boolean): Long {
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    val now by produceState(initialValue = System.currentTimeMillis(), isTicking, lifecycle) {
        value = System.currentTimeMillis()
        if (!isTicking) return@produceState
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                value = System.currentTimeMillis()
                delay(SECOND)
            }
        }
    }
    return now
}

// Music while nothing plays: its speakers under its title, each a quiet row with play where it can start, or that
// there are none yet.
@Composable
private fun Silent(
    state: MusicUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    onOpen: (SheetKey) -> Unit,
    onClose: (() -> Unit)?,
) {
    TitledList(
        title = stringResource(R.string.music_title),
        subtitle = stringResource(R.string.player_idle),
        contentPadding = contentPadding,
        onClose = onClose,
    ) {
        if (state.isEmpty) {
            item {
                MessageState(
                    glyph = Glyph.Speaker,
                    title = stringResource(R.string.music_empty_title),
                    message = stringResource(R.string.music_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.section),
                )
            }
        }
        if (state.idle.isNotEmpty()) {
            item(key = IDLE) {
                Section(modifier = Modifier.padding(horizontal = Spacing.page)) {
                    SectionHeader(title = stringResource(R.string.music_group))
                    IdleSpeakers(speakers = state.idle, onSend = onSend, onOpen = onOpen)
                }
            }
        }
    }
}

/**
 * The [speakers] that play nothing as the rows of one group: each where it is and that it is idle or off, with play
 * where it can start or go on; a tap opens its sheet ([onOpen]).
 */
@Composable
internal fun IdleSpeakers(speakers: List<PlayerUiState>, onSend: SendCommand, onOpen: (SheetKey) -> Unit) {
    SettingsGroup(
        rows =
        speakers.map { speaker ->
            {
                key(speaker.id) {
                    val capabilities = speaker.capabilities
                    val canPlay = capabilities.canPlay || (speaker.isOff && capabilities.canSwitch)
                    PlayerRow(
                        name = speaker.name,
                        detail = listOfNotNull(speaker.room, titleOf(speaker)).joinToString(Formats.SEPARATOR),
                        onTap = { onOpen(SheetKey.Player(speaker.id)) },
                        onPlay =
                        { onSend(playPause(speaker), speaker.subjects, true) }
                            .takeIf { speaker.media != null && canPlay },
                        isPending = speaker.isPending,
                        error = speaker.error?.let { errorText(it) },
                    )
                }
            }
        },
    )
}

/** A section: its header, then its cards. */
@Composable
internal fun Section(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.heading), content = content)
}

/**
 * Where [group] plays, as people say it: "Living Room and Office", each room once, a speaker without one by its name;
 * past three places, the first two and how many more. A group player that names no speakers is its own place.
 */
@Composable
internal fun placeOf(group: SpeakerGroupUiState): String {
    val places = placesOf(group.speakers).ifEmpty { listOf(group.leader.name) }
    return if (places.size > MOST_PLACES) {
        val more = places.size - 2
        pluralStringResource(R.plurals.music_places_more, more, places[0], places[1], more)
    } else {
        ListFormatter.getInstance(LocalConfiguration.current.locales[0]).format(places)
    }
}

// The places named one by one; past them, two and a count.
private const val MOST_PLACES = 3

// How narrow the cover grows at the least, as a share of the page between its margins, before the page scrolls.
private const val LEAST_COVER = 0.6f

private const val SECOND = 1000L

private const val IDLE = "idle"
