package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.tileAspect
import io.github.hazymorning.zuhause.design.state.Placeholder
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * Home while the home is not read yet, as on a first start before the server has answered: the places of what will
 * come, a room's card with the next one at the screen's edge and four tiles under them, in the sizes [columns] gives
 * them, each under the place of its heading, breathing softly, so that the page has its shape at once and nothing
 * jumps as the home arrives. A screen reader hears that the home loads.
 */
internal fun LazyListScope.homeSkeleton(columns: Columns) {
    item(key = SKELETON) {
        val loading = stringResource(R.string.home_loading)
        val aspect = tileAspect(columns)
        Column(
            modifier = Modifier.fillMaxWidth().clearAndSetSemantics { contentDescription = loading },
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            Part {
                // The cards run past the screen's end as the row's do, cut off there.
                Row(
                    modifier = Modifier.fillMaxWidth().wrapContentWidth(align = Alignment.Start, unbounded = true),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
                ) {
                    repeat(ROOMS) { Placeholder(Modifier.width(columns.wide).aspectRatio(aspect)) }
                }
            }
            Part {
                CardGrid(count = TILES) { _, modifier -> Placeholder(modifier.height(Sizes.tile)) }
            }
        }
    }
}

// A part of the page: the place of its heading, a short bar, over [content].
@Composable
private fun Part(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle + Spacing.s),
    ) {
        Placeholder(
            modifier = Modifier.padding(top = Spacing.s).requiredWidth(Sizes.tileColumn).height(Spacing.l),
            shape = CircleShape,
        )
        content()
    }
}

private const val SKELETON = "skeleton"
private const val ROOMS = 2
private const val TILES = 4
