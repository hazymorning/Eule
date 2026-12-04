package io.github.hazymorning.zuhause.media

import androidx.activity.compose.BackHandler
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
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HiddenGrid
import io.github.hazymorning.zuhause.edit.HiddenPart
import io.github.hazymorning.zuhause.edit.HiddenSection
import io.github.hazymorning.zuhause.edit.MusicEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.TabEditHeader
import io.github.hazymorning.zuhause.edit.rememberDragScroll

/**
 * Music in edit mode: every speaker it lists, each as a card of its own in Music's order, to move; a tap opens its
 * sheet, which can also hide it in Music. Bundle, beside the speakers' title, opens the bundles page. Then those hidden there, faint; a tap opens one's sheet to show it again.
 */
@Composable
internal fun MusicInEditMode(
    state: MusicUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    edit: MusicEdit,
) {
    val bar = edit.bar
    val scroll = rememberDragScroll(rememberLazyListState())
    val byId = (state.speakers + state.removed).associateBy { it.id }
    val page = Modifier.padding(horizontal = Spacing.page)
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    HeaderList(
        header = { TabEditHeader(bar = bar) },
        contentPadding = contentPadding,
        scroll = scroll,
    ) {
        item(key = SPEAKERS) {
            Section(modifier = page) {
                SectionHeader(
                    title = stringResource(R.string.edit_music_speakers),
                    action = stringResource(R.string.bundles_bundle),
                    onAction = edit.onBundles,
                )
                ReorderGrid(
                    items = state.speakers.map { it.id },
                    isWide = { true },
                    edit =
                    GridEdit(bar = bar, actions = edit.speakers, label = { byId[it]?.name.orEmpty() }, scroll = scroll),
                    shape = RoundedCornerShape(Radii.card),
                ) { id -> byId[id]?.let { Speaker(player = it, onSend = onSend, isEditing = true) } }
            }
        }
        if (state.removed.isNotEmpty()) {
            item(key = HIDDEN) {
                HiddenSection(
                    modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()).then(page),
                ) {
                    HiddenPart(isShown = true) {
                        HiddenGrid(
                            items = state.removed.map { it.id },
                            isWide = { true },
                            label = { byId[it]?.name.orEmpty() },
                            onTap = edit.speakers.onTap,
                            shape = RoundedCornerShape(Radii.card),
                        ) { id -> byId[id]?.let { Speaker(player = it, onSend = onSend, isEditing = false) } }
                    }
                }
            }
        }
    }
}

// A speaker by itself, without its volume, which edit mode does not change.
@Composable
private fun Speaker(player: PlayerUiState, onSend: SendCommand, isEditing: Boolean) {
    PlayerCard(player = player, onSend = onSend, onOpen = {}, hasVolume = false, isEditing = isEditing)
}

private const val SPEAKERS = "speakers"
private const val HIDDEN = "hidden"
