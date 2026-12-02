package io.github.hazymorning.zuhause.favourites

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.DeviceCards
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.FavouritesEdit
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.RemovedGrid
import io.github.hazymorning.zuhause.edit.RemovedPart
import io.github.hazymorning.zuhause.edit.RemovedSection
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.TabHeader
import io.github.hazymorning.zuhause.edit.longPressToEdit
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.layout.CardKey

/**
 * Favourites: the favourite devices at hand, in the favourites' order, then the scenes and scripts. A long press opens
 * edit mode ([edit]) as on Home: the header holds Undo and Done, the favourites move, a tap changes one and its badge
 * takes it out of the favourites; the scenes give way, and the view ends with the cards taken out and Add card.
 */
@Composable
fun FavouritesScreen(
    state: FavouritesUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    edit: FavouritesEdit = FavouritesEdit(),
) {
    val bar = edit.bar
    val scroll = rememberDragScroll(rememberLazyListState())
    val byKey = (state.favourites + state.removed).associateBy { it.key }
    val removed = state.removed.map { it.key }
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    HeaderList(
        header = {
            TabHeader(bar = bar, onBack = onBack) {
                ScreenHeader(title = stringResource(R.string.home_favourites), onBack = onBack)
            }
        },
        contentPadding = contentPadding,
        modifier = modifier.longPressToEdit(bar.isEditing, bar.onEdit),
        scroll = scroll,
    ) {
        if (state.favourites.isEmpty() && (bar.isEditing || state.scenes.isEmpty())) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Star,
                    title = stringResource(R.string.favourites_empty_title),
                    message = stringResource(R.string.favourites_empty_message),
                )
            }
        }
        // In edit mode the grid stays while it empties, so that its last card fades out.
        if (state.favourites.isNotEmpty() || bar.isEditing) {
            item(key = FAVOURITES) {
                Favourites(cards = state.favourites, byKey = byKey, onSend = onSend, edit = edit, scroll = scroll)
            }
        }
        if (state.scenes.isNotEmpty() && !bar.isEditing) {
            item(key = SCENES) { Scenes(cards = state.scenes, onSend = onSend) }
        }
        if (bar.isEditing && removed.isNotEmpty()) {
            item(key = REMOVED) {
                RemovedSection(
                    modifier =
                    Modifier
                        .animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade())
                        .padding(horizontal = Spacing.page),
                ) {
                    RemovedPart(isShown = true) {
                        RemovedGrid(
                            items = removed,
                            isWide = { byKey[it]?.type == CardType.Media },
                            label = { byKey[it]?.name.orEmpty() },
                            onRestore = edit.onRestore,
                            shape = RoundedCornerShape(Radii.card),
                        ) { key -> byKey[key]?.let { Favourite(card = it, onSend = onSend, note = it.roomName) } }
                    }
                }
            }
        }
        if (bar.isEditing) {
            item(key = ADD) {
                WideButton(
                    text = stringResource(R.string.edit_add_card),
                    onTap = edit.onAddCard,
                    modifier = Modifier.padding(horizontal = Spacing.page),
                )
            }
        }
    }
}

// The favourites, small cards two to a row, speakers and TVs across it; a long press moves one, as on Home.
@Composable
private fun Favourites(
    cards: List<CardUiState>,
    byKey: Map<CardKey, CardUiState>,
    onSend: SendCommand,
    edit: FavouritesEdit,
    scroll: DragScroll,
) {
    ReorderGrid(
        items = cards.map { it.key },
        isWide = { byKey[it]?.type == CardType.Media },
        edit =
        GridEdit(
            bar = edit.bar,
            actions = edit.favourites,
            label = { byKey[it]?.name.orEmpty() },
            scroll = scroll,
        ),
        shape = RoundedCornerShape(Radii.card),
        modifier = Modifier.padding(horizontal = Spacing.page),
    ) { key -> byKey[key]?.let { Favourite(card = it, onSend = onSend, isEditing = edit.bar.isEditing) } }
}

@Composable
private fun Favourite(card: CardUiState, onSend: SendCommand, isEditing: Boolean = false, note: String? = null) {
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isEditing = isEditing,
        note = note,
    )
}

@Composable
private fun Scenes(cards: List<CardUiState>, onSend: SendCommand) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
    ) {
        SectionHeader(title = stringResource(R.string.room_section_scenes))
        DeviceCards(cards = cards, onSend = onSend)
    }
}

private const val EMPTY = "empty"
private const val FAVOURITES = "favourites"
private const val SCENES = "scenes"
private const val REMOVED = "removed"
private const val ADD = "add"
