package io.github.hazymorning.zuhause.media

import android.icu.text.ListFormatter
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.min
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.control.SliderSize
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaKey
import io.github.hazymorning.zuhause.design.media.PlayerCover
import io.github.hazymorning.zuhause.design.media.PlayerProgress
import io.github.hazymorning.zuhause.design.media.PlayerRow
import io.github.hazymorning.zuhause.design.media.PlayerTransport
import io.github.hazymorning.zuhause.design.media.playerWash
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.elapsedAt
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import kotlinx.coroutines.delay

/**
 * Music: a player that fills the screen for the music on top, the one of the speaker Music was opened on or else the
 * first in its order. Its cover stands large at the head, under it what plays and who by, how far it has come,
 * previous, play or pause and next, and one protected volume for all its speakers, which the phone's volume keys turn
 * too. The page is tinted softly by the colour the cover is about, and its accent, as of play, is that colour's.
 * Everything else is one key away, in one sheet: the speakers that play the music and those that could, its source,
 * the other music in the house and the speakers that are silent. While nothing plays, Music lists its speakers, each a
 * quiet row with play where it can start; a tap opens its sheet. In edit mode ([edit]), opened on Home, the speakers
 * are listed one by one to move and to take out of Music.
 */
@Composable
fun MusicScreen(
    state: MusicUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: MusicEdit = MusicEdit(),
) {
    Crossfade(targetState = edit.bar.isEditing, animationSpec = Motion.fade(), label = "music") { isEditing ->
        if (isEditing) {
            MusicInEditMode(
                state = state,
                onSend = onSend,
                contentPadding = contentPadding,
                edit = edit,
            )
        } else {
            Playing(state = state, onSend = onSend, contentPadding = contentPadding)
        }
    }
}

// The player of the music on top, or, while nothing plays, the speakers; the one fades into the other.
@Composable
private fun Playing(state: MusicUiState, onSend: SendCommand, contentPadding: PaddingValues) {
    val sheets = LocalSheets.current
    Crossfade(targetState = state.streams.isEmpty(), animationSpec = Motion.fade(), label = "playing") { isSilent ->
        val group = state.streams.firstOrNull()
        if (isSilent || group == null) {
            Silent(state = state, onSend = onSend, contentPadding = contentPadding, onOpen = sheets::open)
        } else {
            Player(group = group, onSend = onSend, contentPadding = contentPadding, onOpen = sheets::open)
        }
    }
}

// The music of [group] as a player that fills the screen, in the accent of its cover on a page tinted by it. The cover
// is as wide as the page, or as much of the screen's height as leaves the rest in sight. Under it stand what plays with
// how far it has come, the transport, and the volume over the key to everything else; the room the screen has left
// lies between these four in equal parts, and half a part above the cover, so that the page hangs from its head
// without crowding it. The page scrolls where a small screen or large words leave no room.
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
    val seed = rememberCoverColour(leader.media?.picture, cover)
    ZuhauseTheme(accent = seed?.let(Accent::Own) ?: Zuhause.accent) {
        BoxWithConstraints(Modifier.fillMaxSize().playerWash(seed)) {
            val above = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Spacing.m
            val below = contentPadding.calculateBottomPadding() + Spacing.l
            val room = maxHeight - above - below
            val side = min(maxWidth - Spacing.page * 2, room * COVER_SHARE)
            Column(
                modifier =
                Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(start = Spacing.page, end = Spacing.page, top = above, bottom = below)
                    .heightIn(min = room),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                val between = Modifier.weight(1f).heightIn(min = Spacing.xl)
                Spacer(Modifier.weight(ABOVE_SHARE))
                PlayerCover(cover = cover, isPlaying = leader.isPlaying, modifier = Modifier.size(side))
                Spacer(between)
                NowPlaying(leader)
                Spacer(between)
                Keys(leader = leader, onSend = onSend)
                Spacer(between)
                Sound(group = group, volume = volume, onOpen = onOpen)
            }
        }
    }
}

// What plays, and under it how far it has come.
@Composable
private fun NowPlaying(leader: PlayerUiState) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Titles(leader)
        leader.media?.let { Progress(media = it, isPlaying = leader.isPlaying) }
    }
}

// Play or pause in the cover's accent, between previous and next where the player can skip.
@Composable
private fun Keys(leader: PlayerUiState, onSend: SendCommand) {
    val controls = listOf(leader.id)
    PlayerTransport(
        isPlaying = leader.isPlaying,
        onPlayPause = { onSend(playPause(leader), leader.subjects, true) },
        onPrevious =
        { onSend(Command.SkipPrevious(controls), leader.subjects, true) }
            .takeIf { leader.capabilities.canSkipPrevious && leader.isActive },
        onNext = nextOf(leader, onSend),
        isPending = leader.isPending,
    )
}

// The volume of all the music's speakers, and under it the key to everything else, which says where the music plays.
@Composable
private fun Sound(group: SpeakerGroupUiState, volume: CardLevel?, onOpen: (SheetKey) -> Unit) {
    val leader = group.leader
    val places = placeOf(group)
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        if (volume != null) {
            SliderRow(
                level = volume,
                description =
                stringResource(if (group.isGroup) R.string.player_group_volume else R.string.player_volume),
                leadingGlyph = Glyph.Volume,
                size = SliderSize.Sheet,
                face = Zuhause.colours.bg,
                isActive = leader.isPlaying,
            )
        }
        MediaKey(
            glyph = if (group.isGroup) Glyph.Link else Glyph.Speaker,
            text = places,
            onTap = { onOpen(SheetKey.Speakers(leader.id)) },
            description = stringResource(R.string.music_more_key, places),
        )
    }
}

// What plays, as large as a sheet's title, over who it is by, or in that line why the player fails.
@Composable
private fun Titles(leader: PlayerUiState) {
    val colours = Zuhause.colours
    val detail = leader.error?.let { errorText(it) } ?: leader.media?.artist?.takeIf { leader.isActive }
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
        Text(
            text = titleOf(leader),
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
) {
    HeaderList(
        header = {
            TabHeader(title = stringResource(R.string.music_title), subtitle = stringResource(R.string.player_idle))
        },
        contentPadding = contentPadding,
    ) {
        if (state.isEmpty) {
            item {
                MessageState(
                    glyph = Glyph.Speaker,
                    title = stringResource(R.string.music_empty_title),
                    message = stringResource(R.string.music_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.xxxl),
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
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle), content = content)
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

// How much of the room between the status bar and the dock the cover takes at most, so that what plays, its transport
// and its volume stay in sight under it.
private const val COVER_SHARE = 0.46f

// How much of the room between two parts of the player lies above its cover.
private const val ABOVE_SHARE = 0.5f

private const val SECOND = 1000L

private const val IDLE = "idle"
