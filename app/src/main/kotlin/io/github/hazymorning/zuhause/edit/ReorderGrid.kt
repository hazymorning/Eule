package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.card.Carousel
import io.github.hazymorning.zuhause.design.card.columnsIn
import io.github.hazymorning.zuhause.design.edit.LocalRemoveTarget
import io.github.hazymorning.zuhause.design.edit.heldApart
import io.github.hazymorning.zuhause.design.edit.lifted
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlin.time.Duration
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.DurationUnit

/**
 * Cards two to a row, a wide one ([isWide]) across the row, each row as tall as its tallest card, as the card grid has
 * them; one to a row when two would be too narrow at the phone's font scale. In edit mode a long press picks a card up,
 * a touch on its grip at once, and a tap does what [edit] says, such as opening its sheet; outside edit mode every
 * touch is the cards' own. The card follows the finger over all else on the screen ([heldApart]), the others make
 * room, and the list scrolls under a card that rests near its edges; set down on the edit bar, the card is taken off
 * the page, where [edit] can do that. [shape] is the cards' outline. Items that [holdsCards], as a room on Lights
 * holds its lights, move by their grip alone and leave every other touch on them to the cards they hold.
 */
@Composable
fun <K : Any> ReorderGrid(
    items: List<K>,
    isWide: (K) -> Boolean,
    edit: GridEdit<K>,
    shape: Shape,
    modifier: Modifier = Modifier,
    holdsCards: Boolean = false,
    item: @Composable (K) -> Unit,
) {
    Grid(
        items = items,
        isWide = isWide,
        edit = edit,
        shape = shape,
        modifier = modifier,
        kind = if (holdsCards) GridKind.Holders else GridKind.Cards,
        item = item,
    )
}

/**
 * The cards of a section whose form is a row: side by side in the one row that scrolls sideways ([Carousel]), each
 * [itemWidth] wide and none across it. They move, settle and open their sheets as in the grid, and the row scrolls
 * under a card held near either end of it.
 */
@Composable
fun <K : Any> ReorderRow(
    items: List<K>,
    itemWidth: Dp,
    edit: GridEdit<K>,
    shape: Shape,
    modifier: Modifier = Modifier,
    item: @Composable (K) -> Unit,
) {
    val row = remember { GridRow() }
    row.itemWidth = itemWidth
    Carousel(
        itemWidth = itemWidth,
        modifier = modifier.onGloballyPositioned { row.bounds = it.boundsInWindow() },
        state = row.scroll,
    ) {
        Grid(
            items = items,
            isWide = { false },
            edit = edit,
            shape = shape,
            modifier = Modifier,
            kind = GridKind.Cards,
            row = row,
            item = item,
        )
    }
}

// What a grid holds: cards, or items that hold cards of their own.
private enum class GridKind { Cards, Holders }

// A grid laid out as one row: how wide each of its cards is, the row's own scroll and where the row shows in the
// window, as of its last layout.
@Stable
private class GridRow {
    var itemWidth: Dp by mutableStateOf(0.dp)
    val scroll = ScrollState(initial = 0)
    var bounds: Rect = Rect.Zero
}

@Composable
private fun <K : Any> Grid(
    items: List<K>,
    isWide: (K) -> Boolean,
    edit: GridEdit<K>,
    shape: Shape,
    modifier: Modifier,
    kind: GridKind,
    row: GridRow? = null,
    item: @Composable (K) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val state = remember { ReorderState<K>(scope) }
    val wide by rememberUpdatedState(isWide)
    val shown = state.shownFor(items)
    val target = LocalRemoveTarget.current
    SideEffect {
        state.holds(items)
        state.shown = shown
    }
    if (state.dragged != null) {
        edit.scroll?.let { page ->
            AutoScroll(
                state = state,
                scroll = page,
                // The list rests under a finger over the edit bar, which lies past the list's foot.
                speed = { edge, fastest ->
                    if (target.isOver) 0f else page.speedAt(y = state.pointerInWindow.y, edge = edge, fastest = fastest)
                },
                scrollBy = { page.list.scrollBy(it) },
            )
        }
        row?.let { own ->
            AutoScroll(
                state = state,
                scroll = own,
                speed = { edge, fastest ->
                    val shown = own.bounds
                    val at = state.pointerInWindow.x
                    edgeSpeed(at = at, start = shown.left, end = shown.right, edge = edge, fastest = fastest)
                },
                scrollBy = { own.scroll.scrollBy(it) },
            )
        }
    }
    Layout(
        content = {
            shown.forEach { key ->
                key(key) { GridItem(key = key, state = state, edit = edit, shape = shape, kind = kind) { item(key) } }
            }
        },
        modifier =
        modifier
            .onGloballyPositioned { state.coordinates = it }
            .reorderGestures(state = state, edit = edit, isGripOnly = kind == GridKind.Holders),
        measurePolicy = remember(state, row) { gridPolicy(state = state, row = row) { wide(it) } },
    )
}

// A card of the grid: it fades in when it comes after the first layout, and carries the shadow of a lifted card,
// which is drawn over the screen until it has settled. In edit mode it takes no touch itself, so that nothing on it
// acts; TalkBack offers its tap, its moves and taking it off instead. One set down on the edit bar fades away there.
@Composable
private fun <K : Any> GridItem(
    key: K,
    state: ReorderState<K>,
    edit: GridEdit<K>,
    shape: Shape,
    kind: GridKind,
    content: @Composable () -> Unit,
) {
    val appear = remember { Animatable(if (state.isSettled) 0f else 1f) }
    LaunchedEffect(appear) { appear.animateTo(1f, Motion.fade()) }
    val semantics =
        when {
            !edit.isEditing -> Modifier
            kind == GridKind.Holders -> Modifier.holderSemantics(key, state, edit)
            else -> Modifier.editSemantics(key = key, state = state, edit = edit)
        }
    Box(
        modifier =
        Modifier
            .layoutId(key)
            .heldApart(isHeld = key == state.lifted)
            .graphicsLayer { alpha = appear.value * state.shownOf(key) }
            .lifted(isLifted = key == state.dragged, shape = shape)
            .then(semantics),
    ) {
        content()
        if (edit.isEditing && kind != GridKind.Holders) Box(Modifier.matchParentSize().then(blockTouches))
    }
}

// What [scroll] is scrolls ([scrollBy]) while the card being moved rests near one of its edges, as fast as [speed]
// says for an edge that deep and a speed that high at most, and the card stays under the finger. It scrolls once the
// finger has come to rest there for a moment, and then takes up its speed gently: a card on its way past an edge, as
// to the edit bar, leaves it still, however slowly it goes.
@Composable
private fun <K : Any> AutoScroll(
    state: ReorderState<K>,
    scroll: Any,
    speed: (edge: Float, fastest: Float) -> Float,
    scrollBy: suspend (Float) -> Float,
) {
    val density = LocalDensity.current
    val slop = LocalViewConfiguration.current.touchSlop
    val speedNow by rememberUpdatedState(speed)
    LaunchedEffect(state, scroll) {
        val edge = with(density) { Sizes.scrollEdge.toPx() }
        val fastest = with(density) { Sizes.scrollSpeed.toPx() }
        var last = withFrameNanos { it }
        var rested = Duration.ZERO
        var restedAt = state.pointerInWindow
        while (true) {
            val now = withFrameNanos { it }
            val frame = (now - last).nanoseconds
            last = now
            val speed = speedNow(edge, fastest)
            val at = state.pointerInWindow
            // Until the list scrolls, a finger that moves on has not come to rest.
            val movesOn = rested < Timing.scrollDwell && (at - restedAt).getDistance() > slop
            if (speed == 0f || movesOn) {
                rested = Duration.ZERO
                restedAt = at
            } else {
                rested += frame
            }
            val share = ((rested - Timing.scrollDwell) / Timing.scrollRamp).toFloat().coerceIn(0f, 1f)
            val step = speed * share * frame.toDouble(DurationUnit.SECONDS).toFloat()
            if (step != 0f && scrollBy(step) != 0f) state.follow()
        }
    }
}

// Rows of cards as [ReorderGrid] lays them out, or the one row of [ReorderRow]; each card is drawn where the state
// says, on its way to its place.
private fun <K : Any> gridPolicy(state: ReorderState<K>, row: GridRow?, isWide: (K) -> Boolean): MeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val gap = Spacing.grid.roundToPx()
        val byKey = measurables.associateBy { it.layoutId }
        val order = state.shown.filter { it in byKey }
        val metrics =
            if (row == null) {
                val columns = columnsIn(width = constraints.maxWidth.toDp(), fontScale = fontScale).perRow
                GridLayout.Metrics(width = constraints.maxWidth, gap = gap, columns = columns)
            } else {
                // A row is a grid with a column for each card, as wide as they come to side by side.
                val columns = order.size.coerceAtLeast(1)
                val across = row.itemWidth.roundToPx() * columns + gap * (columns - 1)
                GridLayout.Metrics(width = across, gap = gap, columns = columns)
            }
        val width = metrics.width
        val wide = order.associateWith { row == null && (metrics.columns == 1 || isWide(it)) }
        val placeables = HashMap<K, Placeable>()
        order.filter(wide::getValue).forEach { key ->
            placeables[key] = byKey.getValue(key).measure(Constraints(minWidth = width, maxWidth = width))
        }
        val heights =
            order.associateWith { placeables[it]?.height ?: byKey.getValue(it).minIntrinsicHeight(metrics.column) }
        val slots = slotsOf(order = order, isWide = wide::getValue, heightOf = heights::getValue, metrics = metrics)
        val layout = GridLayout(metrics = metrics, slots = slots, heights = heights, wide = wide)
        order.filterNot(wide::getValue).forEach { key ->
            val slot = slots.getValue(key)
            placeables[key] = byKey.getValue(key).measure(Constraints.fixed(width = slot.width, height = slot.height))
        }
        state.measured(layout)
        layout(width, layout.height) {
            order.forEach { key ->
                val position = state.placeOf(key, slots.getValue(key).topLeft)
                placeables.getValue(key).place(position, zIndex = if (key == state.lifted) 1f else 0f)
            }
        }
    }

// In edit mode a card's own controls stay still: this cover takes every touch that lands on the card.
private val blockTouches =
    Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent()
        }
    }
