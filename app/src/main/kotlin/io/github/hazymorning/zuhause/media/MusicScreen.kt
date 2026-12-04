package io.github.hazymorning.zuhause.media

import android.icu.text.ListFormatter
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaKey
import io.github.hazymorning.zuhause.design.media.PlayerRow
import io.github.hazymorning.zuhause.design.media.playerFace
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * Music (reference phone4): what plays where. Each piece of music that plays or is paused is one card, the one of the
 * speaker Music was opened on first: the speaker it plays on, its cover, title and artist, previous, play or pause and
 * next, one protected volume for all its speakers, which the phone's volume keys turn too, and at its foot the rooms
 * it plays in, a key with a link that opens the speakers to group, and where it has sources the one it plays, a key
 * that opens them.
 * Every other speaker is one quiet row under them, with play where it can start; a tap opens its sheet. Each speaker
 * shows once. In edit mode ([edit]), opened on Home, the speakers are listed one by one to move and to take out of
 * Music.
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
            Playing(state = state, onSend = onSend, contentPadding = contentPadding, bar = edit.bar)
        }
    }
}

@Composable
private fun Playing(state: MusicUiState, onSend: SendCommand, contentPadding: PaddingValues, bar: EditBar) {
    val sheets = LocalSheets.current
    val subtitle =
        if (state.playingCount > 0) {
            pluralStringResource(id = R.plurals.music_playing, count = state.playingCount, state.playingCount)
        } else {
            stringResource(R.string.player_idle)
        }
    val page = Modifier.padding(horizontal = Spacing.page)
    val volumes =
        state.streams.associate { group ->
            group.leader.id to key(group.leader.id) { rememberGroupVolume(group, onSend) }
        }
    // The keys turn the music on top: the one Music was opened on, else the first in its order.
    state.streams.firstOrNull()?.let { first -> VolumeKeysTo(volumeKeysOf(first, volumes[first.leader.id], onSend)) }
    HeaderList(
        header = { TabHeader(title = stringResource(R.string.music_title), subtitle = subtitle) },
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
        state.streams.forEach { group ->
            item(key = group.leader.id.value) {
                Stream(
                    group = group,
                    volume = volumes[group.leader.id],
                    onSend = onSend,
                    onOpen = sheets::open,
                    modifier = page,
                )
            }
        }
        if (state.idle.isNotEmpty()) {
            item(key = IDLE) {
                Section(modifier = page) {
                    val title = if (state.streams.isEmpty()) R.string.music_group else R.string.music_others
                    SectionHeader(title = stringResource(title))
                    SettingsGroup(
                        rows =
                        state.idle.map { speaker ->
                            { key(speaker.id) { Idle(speaker = speaker, onSend = onSend, onOpen = sheets::open) } }
                        },
                    )
                }
            }
        }
    }
}

// A piece of music on a card of its own, as a player card looks: raised while it plays, flat and grey while it is
// paused or while its speaker fails, which its state line says in red. Over what plays it names the speaker it plays on, the main one of a group.
// Its foot says where it plays and, with a link, opens the speakers to group where there is any choice or more than
// one volume; a speaker that plays it alone and could not group says only where it is, and nothing where that is its
// name again. A player with sources says which one plays, and opens them.
@Composable
private fun Stream(
    group: SpeakerGroupUiState,
    volume: CardLevel?,
    onSend: SendCommand,
    onOpen: (SheetKey) -> Unit,
    modifier: Modifier,
) {
    val leader = group.leader
    val face = playerFace(isPlaying = leader.isPlaying, isFailing = leader.error != null)
    val places = placeOf(group)
    val hasChoice = group.isEditable || group.speakers.size > 1
    val showsPlace = hasChoice || places != leader.name
    Enclosed(radius = Radii.card, inset = Spacing.inset) {
        Column(
            modifier =
            modifier
                .fillMaxWidth()
                .raisedBy(raise = face.raise, face = face.colour, shape = RoundedCornerShape(Radii.card))
                .padding(Spacing.inset),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            OnSurface(isOn = leader.isPlaying && leader.error == null) {
                Playback(
                    player = leader,
                    onSend = onSend,
                    volume = volume,
                    name = leader.name,
                    isGroupVolume = group.isGroup,
                    face = face.colour,
                )
                if (showsPlace || leader.hasSources) {
                    Foot(
                        leader = leader,
                        places = places,
                        hasChoice = hasChoice,
                        showsPlace = showsPlace,
                        onOpen = onOpen,
                    )
                }
            }
        }
    }
}

// The keys at a card's foot: where its music plays, a link that opens its speakers to group where there is a choice,
// and the source it plays where it has sources.
@Composable
private fun Foot(
    leader: PlayerUiState,
    places: String,
    hasChoice: Boolean,
    showsPlace: Boolean,
    onOpen: (SheetKey) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (showsPlace) {
            val description = if (hasChoice) R.string.music_speakers_key else R.string.music_plays_in
            MediaKey(
                glyph = if (hasChoice) Glyph.Link else Glyph.Speaker,
                text = places,
                onTap = { onOpen(SheetKey.Speakers(leader.id)) }.takeIf { hasChoice },
                description = stringResource(description, places),
            )
        }
        if (leader.hasSources) {
            val source = leader.media?.source ?: stringResource(R.string.player_source)
            MediaKey(
                glyph = Glyph.Music,
                text = source,
                onTap = { onOpen(SheetKey.Sources(leader.id)) },
                description = stringResource(R.string.music_source_key, source),
            )
        }
    }
}

// A speaker that plays nothing: where it is and that it is idle or off, and play where it can start or go on.
@Composable
private fun Idle(speaker: PlayerUiState, onSend: SendCommand, onOpen: (SheetKey) -> Unit) {
    val capabilities = speaker.capabilities
    val canStart = speaker.media != null && (capabilities.canPlay || (speaker.isOff && capabilities.canSwitch))
    PlayerRow(
        name = speaker.name,
        detail = listOfNotNull(speaker.room, titleOf(speaker)).joinToString(Formats.SEPARATOR),
        onTap = { onOpen(SheetKey.Player(speaker.id)) },
        onPlay = { onSend(playPause(speaker), speaker.subjects, true) }.takeIf { canStart },
        isPending = speaker.isPending,
        error = speaker.error?.let { errorText(it) },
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

private const val IDLE = "idle"
