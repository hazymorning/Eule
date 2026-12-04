package io.github.hazymorning.zuhause

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import io.github.hazymorning.zuhause.design.control.RefreshMark
import io.github.hazymorning.zuhause.design.navigation.BarOverlay
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.edit.DragScroll
import io.github.hazymorning.zuhause.edit.dragScrollArea
import kotlin.math.roundToInt

/**
 * A sub view: its sections scroll under the opaque [header], which stays at the top, and fade out where they meet it
 * and where they meet what floats at the bottom, which [contentPadding] keeps the last section clear of. On a tab, a
 * tap on the tab takes it back to the top. With [scroll], the list scrolls under a card being moved near its edges.
 *
 * Unless [isHeaderFixed], the header goes up with the sections as if it were the first of them, and they all fade out
 * under the status bar; once it is fixed again, it slides back to its place.
 *
 * A pull past the top or the end moves the whole page, header and all, and it springs back when let go ([PagePull]);
 * with [onRefresh], a pull down far enough loads the page afresh, its mark turning above the page until it has.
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
    isHeaderFixed: Boolean = true,
    onRefresh: (suspend () -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val pull = rememberPagePull(onRefresh)
    Box(modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas).nestedScroll(pull)) {
        Page(
            header = header,
            contentPadding = contentPadding,
            scroll = scroll,
            isHeaderFixed = isHeaderFixed,
            modifier = Modifier.graphicsLayer { translationY = pull.offset },
            content = content,
        )
        if (onRefresh != null) {
            val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
            RefreshMark(
                progress = { pull.progress },
                isTurning = pull.isRefreshing,
                modifier =
                Modifier
                    .align(Alignment.TopCenter)
                    .graphicsLayer {
                        // In the middle of the room the pull opens above the page.
                        val room = pull.offset.coerceAtLeast(0f)
                        translationY = statusBar.toPx() + (room - Sizes.refreshMark.toPx()) / 2
                    },
            )
        }
    }
}

// The page itself, which a pull moves as a whole.
@Suppress("ComposableLambdaParameterNaming", "ComposableLambdaParameterPosition")
@Composable
private fun Page(
    header: @Composable () -> Unit,
    contentPadding: PaddingValues,
    scroll: DragScroll?,
    isHeaderFixed: Boolean,
    modifier: Modifier,
    content: LazyListScope.() -> Unit,
) {
    val own = rememberLazyListState()
    val list = scroll?.list ?: own
    ScrollsToTop(list)
    val fixed by animateFloatAsState(if (isHeaderFixed) 1f else 0f, Motion.state(), label = "header")
    // How far the sections have taken the header up with them, in pixels: none while it is fixed.
    val gone = { list.headerScrolled() * (1f - fixed) }
    val fade = with(LocalDensity.current) { Sizes.scrollFade.toPx() }
    BarOverlay(
        bar = {
            Box {
                Box(Modifier.goneUp(gone)) { header() }
                StatusBarGround(edge = { gone() / fade })
            }
        },
        modifier = modifier.fillMaxSize().background(Zuhause.colours.canvas),
    ) { padding ->
        val head = padding.calculateTopPadding()
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottom = contentPadding.calculateBottomPadding()
        val covered = PaddingValues(top = if (isHeaderFixed) head else statusBar, bottom = bottom)
        val area = if (scroll == null) Modifier else Modifier.dragScrollArea(scroll, covered)
        LazyColumn(
            state = list,
            // The pull moves the whole page instead of stretching the list under the header.
            overscrollEffect = null,
            modifier =
            Modifier
                .fillMaxSize()
                .then(area)
                .fadingEdges(top = head, bottom = bottom, topShown = { fixed }),
            contentPadding = PaddingValues(bottom = bottom + Spacing.section),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            // The header's room at the head of the sections: they start under it and take it up with them.
            item(key = HEAD) { Spacer(Modifier.fillMaxWidth().height(head)) }
            content()
        }
    }
}

// How far the list has scrolled its first item, the header's room, out of sight: all of it once another item leads.
private fun LazyListState.headerScrolled(): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else Float.MAX_VALUE

// Draws what it holds [gone] pixels higher, no further than its own height, without laying out anew as it goes.
private fun Modifier.goneUp(gone: () -> Float): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        layout(placeable.width, placeable.height) {
            placeable.place(x = 0, y = -gone().coerceIn(0f, placeable.height.toFloat()).roundToInt())
        }
    }

// The ground of the status bar, the canvas, which what scrolls goes under, and under it a soft edge where it fades out
// on its way, as strong as [edge] says: none while the header lies in its place.
@Composable
private fun StatusBarGround(edge: () -> Float) {
    val canvas = Zuhause.colours.canvas
    Column(Modifier.fillMaxWidth()) {
        Spacer(Modifier.fillMaxWidth().windowInsetsTopHeight(WindowInsets.statusBars).background(canvas))
        Spacer(
            Modifier
                .fillMaxWidth()
                .height(Sizes.scrollFade)
                .drawBehind {
                    drawRect(
                        brush = Brush.verticalGradient(listOf(canvas, canvas.copy(alpha = 0f))),
                        alpha = edge().coerceIn(0f, 1f),
                    )
                },
        )
    }
}

private const val HEAD = "headerList.head"
