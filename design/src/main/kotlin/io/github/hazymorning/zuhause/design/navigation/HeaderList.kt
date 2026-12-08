package io.github.hazymorning.zuhause.design.navigation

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
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.control.RefreshMark
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.design.theme.seeThroughHeight
import io.github.hazymorning.zuhause.design.edit.DragScroll
import io.github.hazymorning.zuhause.design.edit.dragScrollArea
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
 * with [onRefresh], a pull down far enough loads the page afresh, its mark turning above the page until it has. With
 * [onClose] instead, a pull down follows the finger, and let go far enough or flung, the page closes, as a sheet
 * does.
 *
 * The list keeps the one gap between all it holds, the gap above every section ([Spacing.section]), under the header
 * and what leads it too: a header ends where its words end ([tabHead]), and nothing in the list keeps room of its own
 * above or below it, which would add to that gap. A page with a large title, as every tab but Home, is a [TitledList].
 *
 * [lead] is what scrolls first, right under the header's room, such as a page's large title; [list] the list's state,
 * where the caller needs to know how far it has scrolled; [end] the room under the last section, above what floats at
 * the bottom, where the page ends on something that sets its own.
 *
 * The header is a slot like any other; the list's items are the trailing lambda, as LazyColumn has them.
 */
@Suppress("ComposableLambdaParameterNaming", "ComposableLambdaParameterPosition")
@Composable
public fun HeaderList(
    header: @Composable () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    scroll: DragScroll? = null,
    list: LazyListState = scroll?.list ?: rememberLazyListState(),
    isHeaderFixed: Boolean = true,
    lead: (@Composable () -> Unit)? = null,
    end: Dp = Spacing.pageEnd,
    onRefresh: (suspend () -> Unit)? = null,
    onClose: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    val pull = rememberPagePull(onRefresh = onRefresh, onClose = onClose)
    Box(modifier = modifier.fillMaxSize().background(Zuhause.colours.bg).nestedScroll(pull)) {
        Page(
            header = header,
            contentPadding = contentPadding,
            scroll = scroll,
            list = list,
            isHeaderFixed = isHeaderFixed,
            lead = lead,
            end = end,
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
    list: LazyListState,
    isHeaderFixed: Boolean,
    lead: (@Composable () -> Unit)?,
    end: Dp,
    modifier: Modifier,
    content: LazyListScope.() -> Unit,
) {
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
        modifier = modifier.fillMaxSize().background(Zuhause.colours.bg),
    ) { padding ->
        val head = padding.calculateTopPadding()
        val statusBar = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val bottom = contentPadding.calculateBottomPadding()
        val covered = PaddingValues(top = if (isHeaderFixed) head else statusBar, bottom = bottom)
        val area = if (scroll == null) Modifier else Modifier.dragScrollArea(scroll, covered)
        // What scrolls fades out under a fixed header as it begins to go under it, and stays in sight under the docked
        // player, which shows it blurred, fading out above the rest.
        val faded = (bottom - seeThroughHeight()).coerceAtLeast(0.dp)
        val headFade = with(LocalDensity.current) { Sizes.headFade.toPx() }
        LazyColumn(
            state = list,
            // The pull moves the whole page instead of stretching the list under the header.
            overscrollEffect = null,
            modifier =
            Modifier
                .fillMaxSize()
                .then(area)
                .fadingEdges(
                    top = head,
                    bottom = faded,
                    topShown = { fixed * (list.headerScrolled() / headFade).coerceAtMost(1f) },
                    topFade = Sizes.headFade,
                ),
            contentPadding = PaddingValues(bottom = bottom + end),
            verticalArrangement = Arrangement.spacedBy(Spacing.section),
        ) {
            // The header's room at the head of the sections, and what leads them: they start under it and take it up
            // with them.
            item(key = HEAD) {
                Column(Modifier.fillMaxWidth()) {
                    Spacer(Modifier.fillMaxWidth().height(head))
                    lead?.invoke()
                }
            }
            content()
        }
    }
}

/**
 * A page with a large title, as every tab and every page one step down from one, such as the licences or all
 * favourites, as a [HeaderList]: its large [title] over its [subtitle] leads the sections, with what stands [below] it,
 * such as Search's field, and goes up with them under the page's [TitleBar], which then comes in with the title small
 * at its start, over one quiet [line] of the bar's own. The page's one [action], such as All off, stands at the bar's
 * end all the while, in the middle of the words beside it: of the large title and its subtitle while they lie at the
 * top, of the bar's own once they have gone up, going up with them on the way ([HeadLevel]). Back is the phone's own;
 * no page has a button for it. With [onClose], a pull down closes the page, as a sheet's does.
 */
@Composable
public fun TitledList(
    title: String,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    line: String? = subtitle,
    action: (@Composable () -> Unit)? = null,
    scroll: DragScroll? = null,
    list: LazyListState = scroll?.list ?: rememberLazyListState(),
    below: (@Composable () -> Unit)? = null,
    end: Dp = Spacing.pageEnd,
    onClose: (() -> Unit)? = null,
    content: LazyListScope.() -> Unit,
) {
    // How far the large title reaches down from the header's room, in pixels: under the bar once scrolled that far.
    var reach by remember { mutableIntStateOf(Int.MAX_VALUE) }
    val isTitleUnder by remember(list) { derivedStateOf { list.headerScrolled() >= reach } }
    val level = rememberHeadLevel(list).takeIf { action != null }
    HeaderList(
        header = { TitleBar(title = title, isTitleShown = isTitleUnder, line = line, action = action, level = level) },
        contentPadding = contentPadding,
        modifier = modifier,
        scroll = scroll,
        list = list,
        lead = {
            // What stands under the title belongs to it, a heading's gap under it.
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
                LargeTitle(
                    title = title,
                    subtitle = subtitle,
                    level = level,
                    modifier = Modifier.onSizeChanged { reach = it.height },
                )
                below?.invoke()
            }
        },
        end = end,
        onClose = onClose,
        content = content,
    )
}

/**
 * A page that is no [HeaderList], such as a player that fills the screen, pulled as one is: past its top or its end it
 * moves and springs back, and with [onClose] a pull down closes it, as a sheet's does.
 */
@Composable
public fun PulledPage(onClose: (() -> Unit)?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val pull = rememberPagePull(onRefresh = null, onClose = onClose)
    Box(modifier = modifier.fillMaxSize().nestedScroll(pull)) {
        Box(modifier = Modifier.fillMaxSize().graphicsLayer { translationY = pull.offset }) { content() }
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
// on its way, as strong as [edge] says: none while the header lies in its place. It takes up none of the header's room,
// which is the header's own, however little that is, as a bar's at rest: else every page's title would stand under
// it, lower than a room's.
@Composable
private fun StatusBarGround(edge: () -> Float) {
    val canvas = Zuhause.colours.bg
    Column(
        Modifier
            .fillMaxWidth()
            .layout { measurable, constraints ->
                val ground = measurable.measure(constraints.copy(minHeight = 0))
                layout(ground.width, 0) { ground.place(x = 0, y = 0) }
            },
    ) {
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
