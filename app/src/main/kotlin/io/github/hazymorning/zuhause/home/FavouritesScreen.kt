package io.github.hazymorning.zuhause.home

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.StepList
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.TabEditHeader
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * The favourites, all of them, as Home shows its first ones in a grid: tiles of the one size, two to a row. Opened from
 * Home's "Show all", it is a page one step down, whose title goes up under its bar; as a tab of the bottom navigation
 * ([isTab]), it has a tab's head. In edit mode ([edit]) the head holds Undo and Done, a card moves by its grip or a
 * long press, a tap opens its sheet and Add card adds one.
 */
@Composable
fun FavouritesScreen(
    state: HomeUiState,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    isTab: Boolean,
    edit: HomeEdit = HomeEdit(),
) {
    val scroll = rememberDragScroll(rememberLazyListState())
    val bar = edit.bar
    val title = stringResource(R.string.home_favourites)
    val count = state.favourites.size
    val subtitle = pluralStringResource(R.plurals.favourites_count, count, count).takeIf { count > 0 }
    val byKey = (state.favourites + state.removedFavourites).associateBy { it.key }
    val page = Modifier.padding(horizontal = Spacing.page)
    val columns = pageColumns(with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() })
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    val sections: LazyListScope.() -> Unit = {
        if (state.favourites.isEmpty() && !bar.isEditing) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Star,
                    title = stringResource(R.string.favourites_empty_title),
                    message = stringResource(R.string.favourites_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.xxxl),
                )
            }
        } else {
            item(key = GRID) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
                    if (bar.isEditing) {
                        SectionHeader(
                            title = title,
                            action = stringResource(R.string.edit_add_card),
                            onAction = edit.onAddCard,
                            modifier = page,
                        )
                    }
                    FavouriteCards(
                        cards = state.favourites,
                        byKey = byKey,
                        form = SectionForm.Grid,
                        columns = columns,
                        onSend = onSend,
                        edit = edit,
                        scroll = scroll,
                    )
                }
            }
        }
    }
    if (!isTab && !bar.isEditing) {
        StepList(
            title = title,
            subtitle = subtitle,
            contentPadding = contentPadding,
            scroll = scroll,
            content = sections,
        )
    } else {
        HeaderList(
            header = { if (bar.isEditing) TabEditHeader(bar = bar) else TabHeader(title = title, subtitle = subtitle) },
            contentPadding = contentPadding,
            scroll = scroll,
            isHeaderFixed = true,
            content = sections,
        )
    }
}

private const val EMPTY = "empty"
private const val GRID = "grid"
