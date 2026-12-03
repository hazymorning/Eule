package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.edit.EditBadge
import io.github.hazymorning.zuhause.design.edit.lifted
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import kotlin.time.Duration.Companion.nanoseconds
import kotlin.time.DurationUnit

/**
 * Cards two to a row, a wide one ([isWide]) across the row, each row as tall as its tallest card, as the card grid has
 * them; one to a row when two would be too narrow at the phone's font scale. A long press picks a card up, and opens
 * edit mode on the way; in edit mode a touch on a card's grip picks it up at once and a tap opens its sheet. The card
 * follows the finger, the others make room, and the list scrolls near its edges. Where [edit] removes cards, each
 * wears the remove badge in edit mode: a tap on it takes the card out, which fades before the others close up.
 * [shape] is the cards' outline. Items that [holdsCards], as a room on Lights holds its lights, leave the touches on
 * those cards to them in edit mode.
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
 * What a view's edit mode lists last, the items taken out of it, laid out as [ReorderGrid] lays out cards: faint, each
 * with the plus badge, which brings it back through [onRestore] as a tap on the item does; it fades on its way.
 */
@Composable
fun <K : Any> RemovedGrid(
    items: List<K>,
    isWide: (K) -> Boolean,
    label: (K) -> String,
    onRestore: (K) -> Unit,
    shape: Shape,
    modifier: Modifier = Modifier,
    item: @Composable (K) -> Unit,
) {
    Grid(
        items = items,
        isWide = isWide,
        edit = GridEdit(bar = EditBar(isEditing = true), actions = GridActions(onTap = onRestore), label = label),
        shape = shape,
        modifier = modifier,
        kind = GridKind.Removed,
        item = item,
    )
}

// What a grid holds: cards, items that hold cards of their own, or the items taken out of a view.
private enum class GridKind { Cards, Holders, Removed }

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
    val acting = edit.fading(state, kind)
    SideEffect {
        state.items = items
        state.shown = shown
        state.leaving.given(items)
    }
    if (state.dragged != null) edit.scroll?.let { AutoScroll(state, it) }
    Layout(
        content = {
            shown.forEach { key ->
                key(key) { GridItem(key = key, state = state, edit = acting, shape = shape, kind = kind) { item(key) } }
            }
        },
        modifier =
        modifier
            .onGloballyPositioned { state.coordinates = it }
            .reorderGestures(state = state, edit = acting, hasBadges = acting.hasBadges(kind)),
        measurePolicy = remember(state) { gridPolicy(state) { wide(it) } },
    )
}

// [edit] whose remove badge, and in a grid of removed items whose tap, fade the item out on its way.
private fun <K : Any> GridEdit<K>.fading(state: ReorderState<K>, kind: GridKind): GridEdit<K> {
    val remove = actions.onRemove
    val tap = actions.onTap
    val fading =
        when {
            kind == GridKind.Removed -> actions.copy(onTap = { key -> if (state.leaving.leave(key)) tap(key) })
            remove != null -> actions.copy(onRemove = { key -> if (state.leaving.leave(key)) remove(key) })
            else -> actions
        }
    return copy(actions = fading)
}

private fun <K : Any> GridEdit<K>.hasBadges(kind: GridKind): Boolean =
    when (kind) {
        GridKind.Cards -> actions.onRemove != null
        GridKind.Holders -> false
        GridKind.Removed -> true
    }

// A card of the grid: it fades in when it comes after the first layout, and out when it is taken out, and carries the
// shadow of a lifted card. In edit mode it takes no touch itself, so that nothing on it acts, but for its badge;
// TalkBack offers its sheet, the moves and its removal instead. A removed one shows faintly.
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
            else -> Modifier.editSemantics(key = key, state = state, edit = edit, isRemoved = kind == GridKind.Removed)
        }
    Box(
        modifier =
        Modifier
            .layoutId(key)
            .graphicsLayer { alpha = appear.value * state.leaving.alphaOf(key) }
            .lifted(isLifted = key == state.dragged, shape = shape)
            .then(semantics),
    ) {
        Box(if (kind == GridKind.Removed) Modifier.alpha(Alphas.hidden) else Modifier) { content() }
        if (edit.isEditing && kind != GridKind.Holders) Box(Modifier.matchParentSize().then(blockTouches))
        if (edit.hasBadges(kind)) Badge(key = key, edit = edit, kind = kind)
    }
}

// The badge at the card's top start corner, in edit mode only: the remove badge, or the plus of a removed card.
@Composable
private fun <K : Any> BoxScope.Badge(key: K, edit: GridEdit<K>, kind: GridKind) {
    val isRestore = kind == GridKind.Removed
    val act = if (isRestore) edit.actions.onTap else edit.actions.onRemove ?: return
    val isEditing = edit.isEditing
    val description = stringResource(if (isRestore) R.string.edit_restore_action else R.string.edit_remove_action)
    Box(Modifier.matchParentSize()) {
        AnimatedVisibility(
            visible = isEditing,
            modifier = Modifier.align(Alignment.TopStart),
            enter = fadeIn(Motion.fade()),
            exit = fadeOut(Motion.fade()),
        ) {
            EditBadge(onTap = { if (isEditing) act(key) }, description = description, isRestore = isRestore)
        }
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

// Rows of cards as [ReorderGrid] lays them out; each card is drawn where the state says, on its way to its place.
private fun <K : Any> gridPolicy(state: ReorderState<K>, isWide: (K) -> Boolean): MeasurePolicy =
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
