package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.edit.lifted
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.DurationUnit

/**
 * Cards two to a row, a wide one ([isWide]) across the row, each row as tall as its tallest card, as the card grid has
 * them; one to a row when two would be too narrow at the phone's font scale. A long press picks a card up, and opens
 * edit mode on the way; in edit mode a touch on a card's grip picks it up at once and a tap opens its sheet. The card
 * follows the finger, the others make room, and the list scrolls near its edges. [shape] is the cards' outline.
 */
@Composable
fun <K : Any> ReorderGrid(
    items: List<K>,
    isWide: (K) -> Boolean,
    edit: GridEdit<K>,
    shape: Shape,
    modifier: Modifier = Modifier,
    item: @Composable (K) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val state = remember { ReorderState<K>(scope) }
    val wide by rememberUpdatedState(isWide)
    val shown = state.shownFor(items)
    SideEffect {
        state.items = items
        state.shown = shown
    }
    if (state.dragged != null) edit.scroll?.let { AutoScroll(state, it) }
    Layout(
        content = {
            shown.forEach { key ->
                key(key) { GridItem(key = key, state = state, edit = edit, shape = shape) { item(key) } }
            }
        },
        modifier = modifier.onGloballyPositioned { state.coordinates = it }.reorderGestures(state, edit),
        measurePolicy = remember(state) { gridPolicy(state) { wide(it) } },
    )
}

// A card of the grid: it fades in when it comes after the first layout, carries the shadow of a lifted card, and in
// edit mode takes no touch itself, so that nothing on it acts; TalkBack offers its sheet and the moves instead.
@Composable
private fun <K : Any> GridItem(
    key: K,
    state: ReorderState<K>,
    edit: GridEdit<K>,
    shape: Shape,
    content: @Composable () -> Unit,
) {
    val appear = remember { Animatable(if (state.isSettled) 0f else 1f) }
    LaunchedEffect(appear) { appear.animateTo(1f, Motion.fade()) }
    Box(
        modifier =
        Modifier
            .layoutId(key)
            .graphicsLayer { alpha = appear.value }
            .lifted(isLifted = key == state.dragged, shape = shape)
            .then(if (edit.isEditing) Modifier.editSemantics(key, state, edit) else Modifier),
    ) {
        content()
        if (edit.isEditing) Box(Modifier.matchParentSize().then(blockTouches))
    }
}

@Composable
private fun <K : Any> Modifier.editSemantics(key: K, state: ReorderState<K>, edit: GridEdit<K>): Modifier {
    val change = stringResource(R.string.edit_change_action)
    val earlier = stringResource(R.string.edit_move_earlier_action)
    val later = stringResource(R.string.edit_move_later_action)
    return clearAndSetSemantics {
        contentDescription = edit.label(key)
        onClick(label = change) {
            edit.actions.onTap(key)
            true
        }
        val shown = state.shown
        val index = shown.indexOf(key)
        customActions =
            listOfNotNull(
                CustomAccessibilityAction(earlier) {
                    moveBy(edit = edit, shown = shown, key = key, by = -1)
                }.takeIf { index > 0 },
                CustomAccessibilityAction(later) {
                    moveBy(edit = edit, shown = shown, key = key, by = 1)
                }.takeIf { index < shown.lastIndex },
            )
    }
}

// Moves [key] one place [by] in [shown], as a drop there would.
private fun <K : Any> moveBy(edit: GridEdit<K>, shown: List<K>, key: K, by: Int): Boolean {
    val index = shown.indexOf(key) + by
    val moved = (shown - key).toMutableList().apply { add(index, key) }
    edit.actions.onMove(key, moved.getOrNull(index + 1), moved.getOrNull(index - 1))
    return true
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

// Rows of cards as [ReorderGrid] lays them out; each card is drawn where the state says, on its way to its place.
private fun <K : Any> gridPolicy(state: ReorderState<K>, isWide: (K) -> Boolean): MeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val width = constraints.maxWidth
        val gap = Spacing.grid.roundToPx()
        val most = Counts.gridColumns
        val columns = if ((width - gap * (most - 1)) / most / fontScale >= Sizes.cardColumn.toPx()) most else 1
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
