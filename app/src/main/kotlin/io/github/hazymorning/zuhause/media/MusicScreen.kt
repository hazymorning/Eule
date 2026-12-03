package io.github.hazymorning.zuhause.media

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
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.media.playerFace
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Music (reference phone4), the one place for all a speaker does: in front, the group a speaker was opened on or what
 * plays, in full, with previous and next and its volume, which the phone's volume keys turn too; the group's speakers,
 * each with its own volume, and those that could join it; its sources; then the other groups and speakers, each a
 * card whose tap brings it to the front ([onChoose]). A long press opens edit mode ([edit]), where the speakers are
 * listed one by one to move and to take out of Music.
 */
@Composable
fun MusicScreen(
    state: MusicUiState,
    onSend: SendCommand,
    onChoose: (ControlId) -> Unit,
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
            Playing(
                state = state,
                onSend = onSend,
                onChoose = onChoose,
                contentPadding = contentPadding,
                bar = edit.bar,
            )
        }
    }
}

@Composable
private fun Playing(
    state: MusicUiState,
    onSend: SendCommand,
    onChoose: (ControlId) -> Unit,
    contentPadding: PaddingValues,
    bar: EditBar,
) {
    val subtitle =
        if (state.playingCount > 0) {
            pluralStringResource(id = R.plurals.music_playing, count = state.playingCount, state.playingCount)
        } else {
            stringResource(R.string.player_idle)
        }
    val page = Modifier.padding(horizontal = Spacing.page)
    val front = state.top
    val volume = front?.let { group -> key(group.leader.id) { rememberGroupVolume(group, onSend) } }
    if (front != null) VolumeKeysTo(volumeKeysOf(front, volume, onSend))
    HeaderList(
        header = { TabHeader(title = stringResource(R.string.music_title), subtitle = subtitle) },
        contentPadding = contentPadding,
        modifier = Modifier.longPressToEdit(bar.isEditing, bar.onEdit),
    ) {
        if (state.isEmpty) {
            item {
                MessageState(
                    glyph = Glyph.Speaker,
                    title = stringResource(R.string.music_empty_title),
                    message = stringResource(R.string.music_empty_body),
                )
            }
        }
        if (front != null) {
            item(key = "playing") { Front(group = front, volume = volume, onSend = onSend, modifier = page) }
            if (front.isEditable) item(key = "group") { SpeakerGroup(group = front, onSend = onSend, modifier = page) }
            if (front.leader.hasSources) {
                item(key = "sources") { Sources(player = front.leader, onSend = onSend, modifier = page) }
            }
        }
        if (state.others.isNotEmpty()) {
            item(key = "others") {
                Section(modifier = page) {
                    SectionHeader(title = stringResource(R.string.music_others))
                    state.others.forEach { group ->
                        PlayerCard(
                            player = group.leader,
                            onSend = onSend,
                            onOpen = { onChoose(group.leader.id) },
                            source = nameOf(group),
                            group = group,
                        )
                    }
                }
            }
        }
    }
}

// The group in front, in full, on a card of its own that looks as a player card does: raised while it plays, flat
// and grey while it is idle, amber while its speaker fails.
@Composable
private fun Front(group: SpeakerGroupUiState, volume: CardLevel?, onSend: SendCommand, modifier: Modifier) {
    val leader = group.leader
    val face = playerFace(isPlaying = leader.isPlaying, isFailing = leader.error != null)
    Playback(
        player = leader,
        onSend = onSend,
        volume = volume,
        modifier =
        modifier
            .fillMaxWidth()
            .raisedBy(raise = face.raise, face = face.colour, shape = RoundedCornerShape(Radii.card))
            .padding(Spacing.inset),
        isGroupVolume = group.isGroup,
        source = nameOf(group),
        face = face.colour,
    )
}

/** A section: its header, then its cards. */
@Composable
internal fun Section(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle), content = content)
}

/**
 * The speakers of [group] and those that could join it, as one list under one title, never behind a switch: the
 * speaker whose music plays first, then each that plays along, then each that could join, each saying where it is
 * and what it does now. A tap on a row adds it or takes it out at once, a ring turning until the home confirms; the
 * title's action groups every one that could join or, once all play along, takes all but the first out. While more
 * than one plays, each has its own protected volume; [volume] is the group's, where nothing above shows it.
 */
@Composable
internal fun SpeakerGroup(
    group: SpeakerGroupUiState,
    onSend: SendCommand,
    modifier: Modifier = Modifier,
    volume: CardLevel? = null,
) {
    val leader = group.leader
    val leaving = group.speakers.filter { it.id != leader.id && it.capabilities.canGroup }.map { it.id }
    val all = group.candidates.map { it.id }
    val groupAll = stringResource(R.string.music_group_all)
    val ungroup = stringResource(R.string.music_group_ungroup)
    // A group player is a lasting group: it is turned off, not taken apart.
    val action =
        when {
            all.isNotEmpty() -> groupAll to { onSend(Command.Join(leader.id, all), leader.subjects, true) }
            leaving.isNotEmpty() && !leader.capabilities.isGroup -> ungroup to { onSend(Command.Unjoin(leaving), leader.subjects, true) }
            else -> null
        }
    Section(modifier = modifier) {
        SectionHeader(
            title = stringResource(R.string.music_group),
            action = action?.first,
            onAction = action?.second ?: {},
        )
        if (volume != null) {
            SliderRow(
                level = volume,
                description = stringResource(R.string.player_group_volume),
                leadingGlyph = Glyph.Volume,
            )
        }
        val rows = group.speakers.map { it to true } + group.candidates.map { it to false }
        SettingsGroup(
            rows =
            rows.map { (speaker, isGrouped) ->
                {
                    val tap = toggle(speaker, isGrouped = isGrouped, group = group)
                    val isFollowed = speaker.id == leader.id && group.isGroup
                    SpeakerRow(
                        name = speaker.name,
                        isGrouped = isGrouped,
                        onToggle = tap?.let { command -> { onSend(command, speaker.subjects, true) } },
                        volume = rememberVolume(speaker, onSend).takeIf { group.isGroup && speaker.canSetVolume },
                        detail = speakerDetail(speaker, isGrouped = isGrouped, isFollowed = isFollowed),
                        isPending = speaker.isPending,
                        error = speaker.error?.let { errorText(it) },
                    )
                }
            },
        )
    }
}

private val PlayerUiState.canSetVolume: Boolean get() = capabilities.canSetVolume && media?.volume != null

// Where a speaker is and what it does: "Kitchen · plays the music" for the one the others follow ([isFollowed]), its
// room for one that plays along or alone, whose playback shows above it, and what it plays now ("Bath · plays Radio",
// "nothing playing", "Off") for one that could join.
@Composable
private fun speakerDetail(speaker: PlayerUiState, isGrouped: Boolean, isFollowed: Boolean): String? {
    val doing =
        when {
            isFollowed -> stringResource(R.string.speaker_leads)
            isGrouped -> null
            speaker.isOff -> stringResource(R.string.speaker_off)
            speaker.isPlaying && speaker.media?.title != null -> stringResource(R.string.speaker_plays, checkNotNull(speaker.media.title))
            else -> stringResource(R.string.player_idle)
        }
    return listOfNotNull(speaker.room, doing).joinToString(Formats.SEPARATOR).ifEmpty { null }
}

// What a tap on a speaker's row does: one that could join joins the leader, one that plays along leaves; the leader
// itself stays, and so does a speaker that cannot leave by itself.
private fun toggle(speaker: PlayerUiState, isGrouped: Boolean, group: SpeakerGroupUiState): Command? =
    when {
        !isGrouped -> Command.Join(group.leader.id, listOf(speaker.id))
        speaker.id != group.leader.id && speaker.capabilities.canGroup -> Command.Unjoin(listOf(speaker.id))
        else -> null
    }
