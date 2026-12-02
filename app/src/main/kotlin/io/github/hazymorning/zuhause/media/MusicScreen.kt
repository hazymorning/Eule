package io.github.hazymorning.zuhause.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.EditBar
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * Music (reference phone4): what plays, each group as one card with its volume; the group's speakers, each with its
 * own volume, and those that could join it; then the other groups and speakers. A long press opens edit mode ([edit]),
 * where the speakers are listed one by one to move and to take out of Music.
 */
@Composable
fun MusicScreen(
    state: MusicUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    onOpenPlayer: (ControlId) -> Unit,
    contentPadding: PaddingValues,
    edit: MusicEdit = MusicEdit(),
) {
    Crossfade(targetState = edit.bar.isEditing, animationSpec = Motion.fade(), label = "music") { isEditing ->
        if (isEditing) {
            MusicInEditMode(
                state = state,
                onBack = onBack,
                onSend = onSend,
                contentPadding = contentPadding,
                edit = edit,
            )
        } else {
            Playing(
                state = state,
                onBack = onBack,
                onSend = onSend,
                onOpenPlayer = onOpenPlayer,
                contentPadding = contentPadding,
                bar = edit.bar,
            )
        }
    }
}

@Composable
private fun Playing(
    state: MusicUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    onOpenPlayer: (ControlId) -> Unit,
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
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.music_title), onBack = onBack, subtitle = subtitle) },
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
        state.top?.let { group ->
            item(key = "playing") {
                PlayerCard(
                    player = group.leader,
                    onSend = onSend,
                    onOpen = { onOpenPlayer(group.leader.id) },
                    modifier = page,
                    source = nameOf(group),
                    // A speaker alone has its volume in its row below.
                    hasVolume = group.isGroup || !group.isEditable,
                    group = group,
                )
            }
            if (group.isEditable) item(key = "group") { SpeakerGroup(group = group, onSend = onSend, modifier = page) }
        }
        if (state.others.isNotEmpty()) {
            item(key = "others") {
                Section(modifier = page) {
                    SectionHeader(title = stringResource(R.string.music_others))
                    state.others.forEach { group ->
                        PlayerCard(
                            player = group.leader,
                            onSend = onSend,
                            onOpen = { onOpenPlayer(group.leader.id) },
                            source = nameOf(group),
                            group = group,
                        )
                    }
                }
            }
        }
    }
}

/** A section: its header, then its cards. */
@Composable
internal fun Section(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader), content = content)
}

/**
 * A speaker group: each speaker that plays in it, with its own protected volume, and each that could join it. A tap on
 * a speaker that plays along takes it out, a tap on one that could join adds it; All adds every one, Ungroup leaves
 * the leader playing alone. The leader itself stays: the others follow it. [volume] is the group's, where no card
 * above shows it.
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
    Section(modifier = modifier) {
        // The chips move under the title when both do not fit on one line, as at a large font scale.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalArrangement = Arrangement.spacedBy(Spacing.buttons),
            itemVerticalAlignment = Alignment.CenterVertically,
        ) {
            SectionHeader(title = stringResource(R.string.music_group), modifier = Modifier.width(IntrinsicSize.Max))
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
                // A group player is a lasting group: it is turned off, not taken apart.
                if (leaving.isNotEmpty() && !leader.capabilities.isGroup) {
                    Chip(
                        text = stringResource(R.string.music_group_ungroup),
                        onTap = { onSend(Command.Unjoin(leaving), leader.subjects, true) },
                        tone = ChipTone.Quiet,
                    )
                }
                if (group.candidates.isNotEmpty()) {
                    val all = Command.Join(leader.id, group.candidates.map { it.id })
                    Chip(
                        text = stringResource(R.string.music_group_all),
                        onTap = { onSend(all, leader.subjects, true) },
                    )
                }
            }
        }
        if (volume != null) {
            SliderRow(
                level = volume,
                description = stringResource(R.string.player_group_volume),
                leadingGlyph = Glyph.Volume,
                isProtected = true,
            )
        }
        val rows = group.speakers.map { it to true } + group.candidates.map { it to false }
        SettingsGroup(
            rows =
            rows.map { (speaker, isGrouped) ->
                {
                    val tap = toggle(speaker, isGrouped = isGrouped, group = group)
                    SpeakerRow(
                        name = speaker.name,
                        isGrouped = isGrouped,
                        onToggle = tap?.let { command -> { onSend(command, speaker.subjects, true) } },
                        volume = rememberVolume(speaker, onSend),
                        error = speaker.error?.let { errorText(it) },
                    )
                }
            },
        )
    }
}

// What a tap on a speaker's row does: one that could join joins the leader, one that plays along leaves; the leader
// itself stays, and so does a speaker that cannot leave by itself.
private fun toggle(speaker: PlayerUiState, isGrouped: Boolean, group: SpeakerGroupUiState): Command? =
    when {
        !isGrouped -> Command.Join(group.leader.id, listOf(speaker.id))
        speaker.id != group.leader.id && speaker.capabilities.canGroup -> Command.Unjoin(listOf(speaker.id))
        else -> null
    }
