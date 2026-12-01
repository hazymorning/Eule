package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The list of All rooms (screens 2): [heading] in `headingL`, then each level's rooms under the
 * level's name, as [tile]s in two columns (one from `TextStyles.scaleOneColumn`); the tiles of one
 * row share the taller height. A level without a name has no heading. [contentPadding] keeps the
 * list clear of the pinned top bar; the list ends `Spacing.listBottom` above the navigation bar.
 */
@Composable
public fun <T> AllRoomsGrid(
    heading: String,
    levels: List<Pair<String?, List<T>>>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues = PaddingValues(),
    tile: @Composable (T) -> Unit,
) {
    val columns = if (TextStyles.fontScale >= TextStyles.scaleOneColumn) 1 else 2
    LazyColumn(modifier = modifier.fillMaxWidth(), state = state, contentPadding = contentPadding) {
        item {
            AppText(
                text = heading,
                style = TextStyles.headingL,
                colour = AppTheme.palette.onSurface,
                maxLines = 2,
                modifier =
                Modifier
                    .padding(start = Spacing.screenMargin, end = Spacing.screenMargin, top = Spacing.s2)
                    .semantics { heading() },
            )
        }
        levels.forEach { (name, rooms) ->
            if (name != null) {
                item {
                    SectionHeading(
                        text = name,
                        modifier = Modifier.padding(horizontal = Spacing.screenMargin).padding(top = Spacing.s3),
                    )
                }
            }
            itemsIndexed(rooms.chunked(columns), key = { _, row -> key(row.first()) }) { index, row ->
                // A heading ends with its own gap to the content; rows without one stand a card gap apart.
                val top = if (index == 0 && name != null) 0.dp else Spacing.cardGap
                TileRow(row = row, columns = columns, modifier = Modifier.padding(top = top), tile = tile)
            }
        }
        item {
            Spacer(Modifier.height(Spacing.listBottom))
            Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
        }
    }
}

@Composable
private fun <T> TileRow(row: List<T>, columns: Int, modifier: Modifier = Modifier, tile: @Composable (T) -> Unit) {
    Row(
        modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Max)
            .padding(horizontal = Spacing.screenMargin),
        horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap),
    ) {
        row.forEach { room ->
            Box(Modifier.weight(1f).fillMaxHeight(), propagateMinConstraints = true) { tile(room) }
        }
        repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
    }
}
