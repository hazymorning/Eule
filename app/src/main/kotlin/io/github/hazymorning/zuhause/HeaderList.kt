package io.github.hazymorning.zuhause

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.dragScrollArea

/**
 * A sub view: its sections scroll under the opaque [header], which stays at the top, and fade out where they meet it
 * and where they meet what floats at the bottom, which [contentPadding] keeps the last section clear of. On a tab, a
 * tap on the tab takes it back to the top. With [scroll], the list scrolls under a card being moved near its edges.
 *
 * The header is a slot like any other; the list's items are the trailing lambda, as LazyColumn has them.
 */
@Suppress("ComposableLambdaParameterNaming", "ComposableLambdaParameterPosition")
@Composable
fun HeaderList(
    header: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    scroll: DragScroll? = null,
    content: LazyListScope.() -> Unit,
) {
    val own = rememberLazyListState()
    val list = scroll?.list ?: own
    ScrollsToTop(list)
    BarOverlay(bar = header, modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas)) { padding ->
        val covered =
            PaddingValues(top = padding.calculateTopPadding(), bottom = contentPadding.calculateBottomPadding())
        val area = if (scroll == null) Modifier else Modifier.dragScrollArea(scroll, covered)
        LazyColumn(
            state = list,
            modifier =
            Modifier
                .fillMaxSize()
                .then(area)
                .fadingEdges(top = covered.calculateTopPadding(), bottom = covered.calculateBottomPadding()),
            contentPadding =
            PaddingValues(
                top = padding.calculateTopPadding() + Spacing.section,
                bottom = contentPadding.calculateBottomPadding() + Spacing.section,
            ),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
            content = content,
        )
    }
}

/**
 * A sub view whose parts fit the screen, as [HeaderList] but in one column: at least as tall as the room between the
 * [header] and what floats at the bottom, so that a weighted spacer in [content] sets its last part right above the
 * dock, in reach of the thumb. Where its parts are taller, it scrolls as the list does.
 */
@Composable
fun HeaderColumn(
    header: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val scroll = rememberScrollState()
    ScrollsToTop(scroll)
    BarOverlay(bar = header, modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas)) { padding ->
        val top = padding.calculateTopPadding()
        val bottom = contentPadding.calculateBottomPadding()
        BoxWithConstraints(modifier = Modifier.fillMaxSize().fadingEdges(top = top, bottom = bottom)) {
            Column(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .heightIn(min = maxHeight)
                    .padding(top = top + Spacing.section, bottom = bottom + Spacing.section),
                content = content,
            )
        }
    }
}
