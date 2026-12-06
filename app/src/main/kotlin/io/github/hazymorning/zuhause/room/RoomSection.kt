package io.github.hazymorning.zuhause.room

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.layout.GroupId
import io.github.hazymorning.zuhause.layout.GroupTopic
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * One section of a room's page, one of the room's groups ([group]), and the cards its page shows there, in the layout's
 * order, in the [form] edit mode gave it: a grid, or a row that scrolls sideways. It is named by the user's [name], or
 * else by its [topic], the kind of card the app made it for.
 */
data class RoomSection(
    val group: GroupId,
    val cards: List<CardUiState>,
    val topic: GroupTopic? = null,
    val name: String? = null,
    val form: SectionForm = SectionForm.Grid,
)

/** The words a section is headed with: the user's name for it, or its topic's. */
@Composable
fun sectionName(section: RoomSection): String =
    section.name ?: stringResource((section.topic ?: GroupTopic.Other).title)

/** The words a section of this topic is headed with until the user names it. */
@get:StringRes
internal val GroupTopic.title: Int
    get() =
        when (this) {
            GroupTopic.Media -> R.string.room_section_media
            GroupTopic.Light -> R.string.room_section_lighting
            GroupTopic.Climate -> R.string.room_section_climate
            GroupTopic.Scene -> R.string.room_section_scenes
            GroupTopic.Safety -> R.string.room_section_security
            GroupTopic.Other -> R.string.room_section_other
        }
