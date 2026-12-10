package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.errorText
import io.github.hazymorning.zuhause.card.nameInRoom
import io.github.hazymorning.zuhause.card.roomBesides
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.PlayerRow
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetFoot
import io.github.hazymorning.zuhause.design.sheet.SheetGap
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * Everything about a piece of music that its player does not show, from the key at the player's foot, in one sheet.
 * First its speakers: the main one, whose music it is and which stays, then those that play it along and those that
 * could, in the order they had when the sheet opened, so a row stays under the finger. A tap on a row adds it or takes
 * it out at once, its mark turning until the home confirms; there is nothing to apply. While more than one plays it,
 * each has its own protected volume, and the phone's volume keys turn all of them as the player's volume does. While
 * two or more could join, "Add all" at its foot adds them, as what the list does as a whole; else while two or more
 * play along, "Remove all" takes them out ([allSpeakers]). Then its source, where it has sources; the [others], the
 * music that plays elsewhere in the house, each of which a tap brings into the player ([onShow]); and the speakers that
 * are [idle] and could not join, each opening its own sheet ([onOpen]), with a chevron and no key of their own, as a
 * sheet keeps no small keys.
 */
@Composable
fun SpeakersSheet(
    group: SpeakerGroupUiState,
    onSend: SendCommand,
    onClose: () -> Unit,
    others: List<SpeakerGroupUiState> = emptyList(),
    idle: List<PlayerUiState> = emptyList(),
    onShow: (ControlId) -> Unit = {},
    onOpen: (SheetKey) -> Unit = {},
) {
    Sheet(
        title = stringResource(R.string.music_group),
        subtitle = whatPlays(group.leader),
        glyph = Glyph.Link,
        isActive = !group.leader.isOff,
        onDismiss = onClose,
        foot = allSpeakers(group = group, onSend = onSend),
    ) {
        SpeakersContent(group = group, onSend = onSend, others = others, idle = idle, onShow = onShow, onOpen = onOpen)
    }
}

/** What [SpeakersSheet] holds. */
@Composable
internal fun SpeakersContent(
    group: SpeakerGroupUiState,
    onSend: SendCommand,
    others: List<SpeakerGroupUiState> = emptyList(),
    idle: List<PlayerUiState> = emptyList(),
    onShow: (ControlId) -> Unit = {},
    onOpen: (SheetKey) -> Unit = {},
) {
    val leader = group.leader
    VolumeKeysTo(volumeKeysOf(group, rememberGroupVolume(group, onSend), onSend))
    val listed = group.speakers + group.candidates
    val order = remember(leader.id) { listed.map { it.id } }
    val rows = order.mapNotNull { id -> listed.find { it.id == id } } + listed.filter { it.id !in order }
    val members = group.members.map { it.id }.toSet()
    Column(modifier = Modifier.endingOnWords(), verticalArrangement = Arrangement.spacedBy(SheetGap)) {
        SettingsGroup(
            rows =
            rows.map { speaker ->
                {
                    key(speaker.id) {
                        Choice(speaker = speaker, isGrouped = speaker.id in members, group = group, onSend = onSend)
                    }
                }
            },
        )
        Sources(player = leader, onSend = onSend)
        if (others.isNotEmpty()) {
            Labelled(label = stringResource(R.string.music_also)) {
                SettingsGroup(
                    rows =
                    others.map { other ->
                        {
                            key(other.leader.id) {
                                PlayerRow(
                                    name = placeOf(other),
                                    detail = whatPlays(other.leader),
                                    onTap = { onShow(other.leader.id) },
                                    onPlay = null,
                                )
                            }
                        }
                    },
                )
            }
        }
        if (idle.isNotEmpty()) {
            Labelled(label = stringResource(R.string.music_others)) {
                IdleSpeakers(speakers = idle, onSend = onSend, onOpen = onOpen, canPlayHere = false)
            }
        }
    }
}

/**
 * The foot of [SpeakersSheet], with its one answer for several speakers at once: all that could join, else all that
 * play along, while they are two or more; one alone has its own row, and with none the sheet has no foot. A group
 * player is a lasting group: it is turned off, not taken apart.
 */
@Composable
internal fun allSpeakers(group: SpeakerGroupUiState, onSend: SendCommand): SheetFoot? {
    val leader = group.leader
    val joining = group.candidates.map { it.id }
    val leaving = group.speakers.filter { it.id != leader.id && it.capabilities.canGroup }.map { it.id }
    val (text, command) =
        when {
            joining.size >= 2 -> R.string.music_speakers_all to Command.Join(leader.id, joining)
            leaving.size >= 2 && !leader.capabilities.isGroup -> R.string.music_speakers_none to Command.Unjoin(leaving)
            else -> return null
        }
    val answer = SheetAction(text = stringResource(text), onTap = { onSend(command, leader.subjects, true) })
    return SheetFoot.Answers(listOf(answer))
}

@Composable
private fun Choice(speaker: PlayerUiState, isGrouped: Boolean, group: SpeakerGroupUiState, onSend: SendCommand) {
    val command = toggle(speaker, isGrouped = isGrouped, group = group)
    val canSetVolume = speaker.capabilities.canSetVolume && speaker.media?.volume != null
    SpeakerRow(
        name = nameInRoom(speaker.name, speaker.room, LocalConfiguration.current.locales[0]),
        isGrouped = isGrouped,
        onToggle = command?.let { { onSend(it, speaker.subjects, true) } },
        volume = rememberVolume(speaker, onSend).takeIf { group.isGroup && isGrouped && canSetVolume },
        detail = speakerDetail(speaker, isGrouped = isGrouped, isMain = speaker.id == group.leader.id),
        isPending = speaker.isPending,
        error = speaker.error?.let { errorText(it) },
    )
}

/** What [player] plays, for a sheet's subtitle: the title and the artist ("Weightless · Marconi Union"). */
@Composable
internal fun whatPlays(player: PlayerUiState): String =
    listOfNotNull(titleOf(player), player.media?.artist?.takeIf { player.isActive }).joinToString(Formats.SEPARATOR)

// Where a speaker is, that it is the main one, which the others join and which stays ("Living Room · Main speaker"),
// and for one that could join what it does now ("Bath · plays Radio", "Bath · Radio paused", "Nothing playing",
// "Off"), so a tap never interrupts something unseen.
@Composable
private fun speakerDetail(speaker: PlayerUiState, isGrouped: Boolean, isMain: Boolean): String? {
    val title = speaker.media?.title
    val doing =
        when {
            isMain -> stringResource(R.string.speaker_main)
            isGrouped -> null
            speaker.isOff -> stringResource(R.string.speaker_off)
            speaker.isPlaying && title != null -> stringResource(R.string.speaker_plays, title)
            speaker.isActive && title != null -> stringResource(R.string.speaker_paused, title)
            else -> stringResource(R.string.player_idle)
        }
    val room = roomBesides(speaker.name, speaker.room)
    return listOfNotNull(room, doing).joinToString(Formats.SEPARATOR).ifEmpty { null }
}

// What a tap on a speaker's row does: one that could join joins the leader, one that plays along leaves; the leader
// itself stays, and so does a speaker that cannot leave by itself.
private fun toggle(speaker: PlayerUiState, isGrouped: Boolean, group: SpeakerGroupUiState): Command? =
    when {
        !isGrouped -> Command.Join(group.leader.id, listOf(speaker.id))
        speaker.id != group.leader.id && speaker.capabilities.canGroup -> Command.Unjoin(listOf(speaker.id))
        else -> null
    }
