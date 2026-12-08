package io.github.hazymorning.zuhause.home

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
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.card.pageColumns
import io.github.hazymorning.zuhause.design.edit.rememberDragScroll
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.HeaderList
import io.github.hazymorning.zuhause.design.navigation.StepList
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * The favourites, all of them, as Home shows its first ones in a grid: two to a row, each on one line in half of it.
 * Opened from Home's "Show all", it is a page one step down, whose title goes up under its bar; as a tab of the bottom
 * navigation ([isTab]), it has a tab's head. In edit mode ([edit]) it stays as it is: a card moves by its grip or a
 * long press and, set down on the edit bar, leaves the favourites, and a tap opens its sheet.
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
    val title = stringResource(R.string.home_favourites)
    val count = state.favourites.size
    val subtitle = pluralStringResource(R.plurals.favourites_count, count, count).takeIf { count > 0 }
    val byKey = state.favourites.associateBy { it.key }
    val columns = pageColumns(with(LocalDensity.current) { LocalWindowInfo.current.containerSize.width.toDp() })
    val sections: LazyListScope.() -> Unit = {
        if (state.favourites.isEmpty()) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Star,
                    title = stringResource(R.string.favourites_empty_title),
                    message = stringResource(R.string.favourites_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.section),
                )
            }
        } else {
            item(key = GRID) {
                HomeCards(
                    cards = state.favourites,
                    form = SectionForm.Grid,
                    columns = columns,
                    onSend = onSend,
                    edit =
                    GridEdit(
                        isEditing = edit.isEditing,
                        actions = edit.favourites,
                        label = { byKey[it]?.name.orEmpty() },
                        scroll = scroll,
                    ),
                    isCompact = true,
                )
            }
        }
    }
    if (isTab) {
        HeaderList(
            header = { TabHeader(title = title, subtitle = subtitle) },
            contentPadding = contentPadding,
            scroll = scroll,
            isHeaderFixed = true,
            content = sections,
        )
    } else {
        StepList(
            title = title,
            subtitle = subtitle,
            contentPadding = contentPadding,
            scroll = scroll,
            content = sections,
        )
    }
}

private const val EMPTY = "empty"
private const val GRID = "grid"
