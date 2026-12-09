package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.hazymorning.zuhause.PageSection
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.room.roomCardHeight
import io.github.hazymorning.zuhause.design.room.roomCardWidth
import io.github.hazymorning.zuhause.design.state.Placeholder
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * Home while there is no home to show yet, as on the first start after signing in, before the server has answered: the
 * places of what will come, a room's card with the next one at the screen's edge and four tiles under the place of
 * their heading, in the sizes [columns] gives them and in the rhythm of Home's sections, breathing softly, so that the
 * page has its shape at once. As the home arrives, the places fade out quickly and its sections fade in after them,
 * the one at a time, as screens fade through one another. Every later start shows the home as last seen at once
 * instead. A screen reader hears that the home loads.
 */
internal fun LazyListScope.homeSkeleton(columns: Columns) {
    item(key = SKELETON) {
        val loading = stringResource(R.string.home_loading)
        Column(
            modifier =
            Modifier
                .animateItem(fadeInSpec = null, placementSpec = null, fadeOutSpec = Motion.fadeBeforeMove())
                .fillMaxWidth()
                .clearAndSetSemantics { contentDescription = loading },
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            Part(isHeaded = false) {
                // The cards run past the screen's end as the row's do, cut off there.
                Row(
                    modifier = Modifier.fillMaxWidth().wrapContentWidth(align = Alignment.Start, unbounded = true),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.item),
                ) {
                    repeat(ROOMS) { Placeholder(Modifier.width(roomCardWidth(columns)).height(roomCardHeight())) }
                }
            }
            Part(isHeaded = true) {
                CardGrid(count = TILES) { _, modifier -> Placeholder(modifier.height(Sizes.tile)) }
            }
        }
    }
}

// A part of the page, laid out as a section is ([PageSection]): where it has a heading ([isHeaded]), the place of it, a
// short bar in a row as tall as a heading's, a heading's gap over [content]; without one, [content] alone.
@Composable
private fun Part(isHeaded: Boolean, content: @Composable () -> Unit) {
    Column(
        modifier = Modifier.padding(horizontal = Spacing.page),
        verticalArrangement = Arrangement.spacedBy(Spacing.heading),
    ) {
        if (isHeaded) {
            Box(Modifier.height(Sizes.titleRow), contentAlignment = Alignment.CenterStart) {
                Placeholder(
                    modifier = Modifier.requiredWidth(Sizes.tileColumn).height(Sizes.placeholderWords),
                    shape = rounded(Radii.mark),
                )
            }
        }
        content()
    }
}

private const val SKELETON = "skeleton"
private const val ROOMS = 2
private const val TILES = 4
