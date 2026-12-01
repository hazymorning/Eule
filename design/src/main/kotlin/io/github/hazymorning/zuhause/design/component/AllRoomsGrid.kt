package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The grid of All rooms (screens 2): [heading] in `headingL`, then each level's rooms under the
 * level's name, as [tile]s in two columns (one from `TextStyles.scaleOneColumn`), `Spacing.cardGap`
 * apart; the headings span the full width. Every tile has the same height, so the rows line up. A
 * level without a name has no heading. With [move], a tile picked up in edit mode moves across rows
 * and columns. [contentPadding] keeps the grid clear of the pinned top bar; it ends
 * `Spacing.listBottom` above the navigation bar.
 */
@Composable
public fun <T : Any> AllRoomsGrid(
    heading: String,
    levels: List<Pair<String?, List<T>>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    state: LazyGridState = rememberLazyGridState(),
    contentPadding: PaddingValues = PaddingValues(),
    move: MoveState? = null,
    isEditing: Boolean = false,
    tile: @Composable (T) -> Unit,
) {
    val columns = if (TextStyles.fontScale >= TextStyles.scaleOneColumn) 1 else 2
    val direction = LocalLayoutDirection.current
    val padding =
        PaddingValues(
            start = contentPadding.calculateStartPadding(direction) + Spacing.screenMargin,
            top = contentPadding.calculateTopPadding(),
            end = contentPadding.calculateEndPadding(direction) + Spacing.screenMargin,
            bottom = contentPadding.calculateBottomPadding(),
        )
    LazyVerticalGrid(
        columns = GridCells.Fixed(columns),
        modifier = modifier.fillMaxWidth().then(if (move == null) Modifier else Modifier.move(move, isEditing)),
        state = state,
        contentPadding = padding,
        horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap),
    ) {
        wide(HEADING_KEY) {
            AppText(
                text = heading,
                style = TextStyles.headingL,
                colour = AppTheme.palette.onSurface,
                maxLines = 2,
                modifier = Modifier.padding(top = Spacing.s2).semantics { heading() },
            )
        }
        levels.forEachIndexed { level, (name, rooms) ->
            level(
                index = level,
                name = name,
                rooms = move?.shown(rooms, key) ?: rooms,
                key = key,
                columns = columns,
                move = move,
                tile = tile,
            )
        }
        wide(END_KEY) {
            Column {
                Spacer(Modifier.height(Spacing.listBottom))
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        }
    }
}

// A level's heading, when it has a name, and its tiles.
@Suppress("LongParameterList") // A level needs the grid's own key, columns, move and tile.
private fun <T : Any> LazyGridScope.level(
    index: Int,
    name: String?,
    rooms: List<T>,
    key: (T) -> Any,
    columns: Int,
    move: MoveState?,
    tile: @Composable (T) -> Unit,
) {
    if (name != null) {
        wide(LEVEL_KEY + index) {
            SectionHeading(text = name, modifier = Modifier.padding(top = Spacing.s3), isName = true)
        }
    }
    itemsIndexed(rooms, key = { _, room -> key(room) }) { position, room ->
        // A heading ends with its own gap to the tiles; other rows stand a card gap apart.
        val top = if (position < columns && name != null) 0.dp else Spacing.cardGap
        val moving =
            if (move == null) {
                Modifier
            } else {
                Modifier.moving(state = move, key = key(room), radius = Radii.roomTile, scope = this)
            }
        Box(moving.padding(top = top), propagateMinConstraints = true) { tile(room) }
    }
}

// An item across every column.
private fun LazyGridScope.wide(key: Any, content: @Composable () -> Unit) {
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
}

private const val HEADING_KEY = "heading"
private const val END_KEY = "end"
private const val LEVEL_KEY = "level "
