package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.card.LocalTileSlot
import io.github.hazymorning.zuhause.design.card.TileSlot
import io.github.hazymorning.zuhause.design.card.alignFeet
import io.github.hazymorning.zuhause.design.edit.lifted
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.DurationUnit

/**
 * Cards two to a row, a wide one ([isWide]) across the row, each row as tall as its tallest card, as the card grid has
 * them; one to a row when two would be too narrow at the phone's font scale. In edit mode a long press picks a card up,
 * a touch on its grip at once, and a tap opens its sheet, where it can also be hidden; outside edit mode every touch is
 * the cards' own. The card follows the finger, the others make room, and the list scrolls near its edges. [shape] is
 * the cards' outline. Items that [holdsCards], as a room on Lights holds its lights, move by their grip alone and leave
 * every other touch on them to the cards they hold.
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
 * What a view's edit mode lists last, the items hidden there, laid out as [ReorderGrid] lays out cards but faint and
 * in their own order; a tap opens an item's sheet ([onTap]), which shows it again.
 */
@Composable
fun <K : Any> HiddenGrid(
    items: List<K>,
    isWide: (K) -> Boolean,
    label: (K) -> String,
    onTap: (K) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    item: @Composable (K) -> Unit,
) {
    Grid(
        items = items,
        isWide = isWide,
        edit = GridEdit(bar = EditBar(isEditing = true), actions = GridActions(onTap = onTap), label = label),
        shape = shape,
        modifier = modifier,
        kind = GridKind.Hidden,
        item = item,
    )
}

// What a grid holds: cards, items that hold cards of their own, or the items hidden in a view.
private enum class GridKind { Cards, Holders, Hidden }

@Composable
private fun <K : Any> Grid(
    items: List<K>,
    isWide: (K) -> Boolean,
    edit: GridEdit<K>,
    shape: Shape,
    modifier: Modifier,
    kind: GridKind,
    item: @Composable (K) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val state = remember { ReorderState<K>(scope) }
    val wide by rememberUpdatedState(isWide)
    val shown = state.shownFor(items)
    val tiles = remember { HashMap<K, TileSlot>() }
    SideEffect {
        state.items = items
        state.shown = shown
        tiles.keys.retainAll(shown.toSet())
    }
    if (state.dragged != null) edit.scroll?.let { AutoScroll(state, it) }
    Layout(
        content = {
            shown.forEach { key ->
                key(key) {
                    // Cards share their rows' lines; items that hold cards leave that to the grids they hold.
                    val tile = if (kind == GridKind.Holders) null else tiles.getOrPut(key) { TileSlot() }
                    CompositionLocalProvider(LocalTileSlot provides tile) {
                        GridItem(key = key, state = state, edit = edit, shape = shape, kind = kind) { item(key) }
                    }
                }
            }
        },
        modifier =
        modifier
            .onGloballyPositioned { state.coordinates = it }
            .reorderGestures(state = state, edit = edit, isGripOnly = kind == GridKind.Holders),
        measurePolicy = remember(state) { gridPolicy(state, tiles) { wide(it) } },
    )
}

// A card of the grid: it fades in when it comes after the first layout, and carries the shadow of a lifted card. In
// edit mode it takes no touch itself, so that nothing on it acts; TalkBack offers its sheet and the moves instead. A
// hidden one shows faintly.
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
            else -> Modifier.editSemantics(key = key, state = state, edit = edit, isHidden = kind == GridKind.Hidden)
        }
    Box(
        modifier =
        Modifier
            .layoutId(key)
            .graphicsLayer { alpha = appear.value }
            .lifted(isLifted = key == state.dragged, shape = shape)
            .then(semantics),
    ) {
        Box(if (kind == GridKind.Hidden) Modifier.alpha(Alphas.hidden) else Modifier) { content() }
        if (edit.isEditing && kind != GridKind.Holders) Box(Modifier.matchParentSize().then(blockTouches))
    }
}

// The list scrolls while the card being moved is held near its top or bottom, and the card stays under the finger.
@Composable
private fun <K : Any> AutoScroll(state: ReorderState<K>, scroll: DragScroll) {
    val density = LocalDensity.current
    LaunchedEffect(state, scroll) {
        val edge = with(density) { Sizes.scrollEdge.toPx() }
        val fastest = with(density) { Sizes.scrollSpeed.toPx() }
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val seconds = (now - last).nanoseconds.toDouble(DurationUnit.SECONDS).toFloat()
            last = now
            val step = scroll.speedAt(y = state.pointerInWindow.y, edge = edge, fastest = fastest) * seconds
            if (step != 0f && scroll.list.scrollBy(step) != 0f) state.follow()
        }
    }
}

// Rows of cards as [ReorderGrid] lays them out; each card is drawn where the state says, on its way to its place. The
// cards of a row, as their [tiles] tell it, hold their words above the tallest control at the foot of any of them.
private fun <K : Any> gridPolicy(
    state: ReorderState<K>,
    tiles: Map<K, TileSlot>,
    isWide: (K) -> Boolean,
): MeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = Spacing.grid.roundToPx()
        val most = Counts.gridColumns
        val columns = if ((width - gap * (most - 1)) / most / fontScale >= Sizes.tileColumn.toPx()) most else 1
        val metrics = GridLayout.Metrics(width = width, gap = gap, columns = columns)
        val byKey = measurables.associateBy { it.layoutId }
        val order = state.shown.filter { it in byKey }
        val wide = order.associateWith { columns == 1 || isWide(it) }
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
        order.groupBy { slots.getValue(it).top }.values.forEach { row -> alignFeet(row.mapNotNull(tiles::get)) }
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
