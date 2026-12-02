package io.github.hazymorning.zuhause.media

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
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId

/** Music (reference phone4): what plays, the speaker group with a volume per speaker, and the other speakers. */
@Composable
fun MusicScreen(
    state: MusicUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    onOpenPlayer: (ControlId) -> Unit,
    contentPadding: PaddingValues,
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
        state.nowPlaying?.let { player ->
            item(key = "playing") {
                PlayerCard(
                    player = player,
                    onSend = onSend,
                    onOpen = { onOpenPlayer(player.id) },
                    modifier = page,
                    source = nameWithGroup(player),
                    hasVolume = player !in state.group?.members.orEmpty(),
                )
            }
        }
        state.group?.let { group ->
            item(key = "group") { SpeakerGroup(group = group, onSend = onSend, modifier = page) }
        }
        if (state.others.isNotEmpty()) {
            item(key = "others") {
                Section(modifier = page) {
                    SectionHeader(title = stringResource(R.string.music_others))
                    state.others.forEach { player ->
                        PlayerCard(player = player, onSend = onSend, onOpen = { onOpenPlayer(player.id) })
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
 * The speaker group: a tap on a speaker adds it to the group or takes it out, All adds every speaker, Ungroup leaves
 * the first one playing alone. Each grouped speaker has its own protected volume.
 */
@Composable
internal fun SpeakerGroup(group: SpeakerGroupUiState, onSend: SendCommand, modifier: Modifier = Modifier) {
    val leader = group.leader
    val others = group.members.drop(1).map { it.id }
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
                if (others.isNotEmpty()) {
                    Chip(
                        text = stringResource(R.string.music_group_ungroup),
                        onTap = { onSend(Command.Unjoin(others), leader.subjects, true) },
                        tone = ChipTone.Quiet,
                    )
                }
                if (group.ungrouped.isNotEmpty()) {
                    Chip(
                        text = stringResource(R.string.music_group_all),
                        onTap = {
                            onSend(Command.Join(leader.id, group.ungrouped.map { it.id }), leader.subjects, true)
                        },
                    )
                }
            }
        }
        val rows = group.members.map { it to true } + group.ungrouped.map { it to false }
        SettingsGroup(
            rows =
            rows.map { (speaker, isGrouped) ->
                {
                    SpeakerRow(
                        name = speaker.name,
                        isGrouped = isGrouped,
                        onToggle = {
                            val command =
                                when {
                                    !isGrouped -> Command.Join(leader.id, listOf(speaker.id))
                                    group.members.size > 1 -> Command.Unjoin(listOf(speaker.id))
                                    else -> null
                                }
                            command?.let { onSend(it, speaker.subjects, true) }
                        },
                        volume = rememberVolume(speaker, onSend),
                        error = speaker.error?.let { errorText(it) },
                    )
                }
            },
        )
    }
}
