package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.MovingPart
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.rememberDragScroll

/**
 * Music in edit mode: every speaker it lists under Music's own head, each as a card of its own in Music's order, to
 * move; a tap opens its sheet, and a speaker set down on the edit bar leaves Music.
 */
@Composable
internal fun MusicInEditMode(
    state: MusicUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: MusicEdit,
) {
    val scroll = rememberDragScroll(rememberLazyListState())
    val byId = state.speakers.associateBy { it.id }
    HeaderList(
        header = {
            TabHeader(
                title = stringResource(R.string.music_title),
                subtitle = stringResource(R.string.edit_music_speakers),
            )
        },
        contentPadding = contentPadding,
        scroll = scroll,
    ) {
        item(key = SPEAKERS) {
            MovingPart(modifier = Modifier.padding(horizontal = Spacing.page)) {
                ReorderGrid(
                    items = state.speakers.map { it.id },
                    isWide = { true },
                    edit =
                    GridEdit(
                        isEditing = true,
                        actions = edit.speakers,
                        label = { byId[it]?.name.orEmpty() },
                        scroll = scroll,
                    ),
                    shape = RoundedCornerShape(Radii.card),
                ) { id -> byId[id]?.let { Speaker(player = it, onSend = onSend) } }
            }
        }
    }
}

// A speaker by itself, without its volume, which edit mode does not change.
@Composable
private fun Speaker(player: PlayerUiState, onSend: SendCommand) {
    PlayerCard(player = player, onSend = onSend, onOpen = {}, hasVolume = false, isEditing = true)
}

private const val SPEAKERS = "speakers"
