package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.card.Carousel
import io.github.hazymorning.zuhause.design.card.columnsIn
import io.github.hazymorning.zuhause.design.edit.LocalRemoveTarget
import io.github.hazymorning.zuhause.design.edit.heldApart
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.clipToShadows
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.lifted
import kotlin.math.roundToInt

/**
 * Cards two to a row, a wide one ([isWide]) across the row, each row as tall as its tallest card, as the card grid has
 * them; one to a row when two would be too narrow at the phone's font scale. In edit mode a long press picks a card up,
 * a touch on its grip at once, and a tap does what [edit] says, such as opening its sheet; outside edit mode every
 * touch is the cards' own. The card follows the finger over all else on the screen ([heldApart]), the others make
 * room, and the list scrolls under a card that rests near its edges; set down on the edit bar, the card is taken off
 * the page, where [edit] can do that. [shape] is the cards' outline. Items that [holdsCards], as a room on Lights
 * holds its lights, move by their grip alone and leave every other touch on them to the cards they hold; they lie a
 * section's gap apart ([Spacing.section]), as sections do, where cards lie a grid's ([Spacing.item]). A grid
 * [cut] short ends under the last card it shows and lays the rest out under that, to grow to as it unfolds. Until it is
 * whole it clips what lies past its foot, the shadows of its cards aside, and while it grows or shrinks what it grows
 * to fades into the page over [Sizes.scrollFade] above its foot rather than being cut off there. As cards come, go or
 * move between its rows, the grid grows or shrinks with them, so that what lies under it follows.
 */
@Composable
fun <K : Any> ReorderGrid(
    items: List<K>,
    isWide: (K) -> Boolean,
    edit: GridEdit<K>,
    shape: Shape,
    modifier: Modifier = Modifier,
    holdsCards: Boolean = false,
    cut: GridCut? = null,
    item: @Composable (K) -> Unit,
) {
    Grid(
        items = items,
        isWide = isWide,
        edit = edit,
        shape = shape,
        modifier = modifier,
        kind = if (holdsCards) GridKind.Holders else GridKind.Cards,
        cut = cut,
        item = item,
    )
}

/**
 * A grid cut short: it shows its first [shown] cards, and the rest as far as it is [unfolded], from not at all (0) to
 * whole (1), growing to them as they fade in, and as far as they are [revealed], where they fade in or out apart from
 * its growing, as when it unfolds at a stroke. Until it unfolds at all, the rest are not placed: neither drawn, nor
 * touched, nor read out.
 */
class GridCut(val shown: Int, val unfolded: () -> Float, val revealed: () -> Float = { 1f }) {
    // Where the grid's foot would fade out, in pixels down from its top, and how much of that fade shows, as its last
    // measure found.
    internal var softFrom: Float = 0f
    internal var softShown: Float = 0f

    // Where the grid's foot fades out while it grows or shrinks; null at rest, where it is cut off plainly.
    internal fun softFoot(): Float? = softFrom.takeIf { unfolded() > 0f && unfolded() < 1f }

    // How much of the rest shows.
    internal fun restShown(): Float = unfolded() * revealed()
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
    cut: GridCut? = null,
    item: @Composable (K) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val state = remember { ReorderState<K>(scope) }
    val wide by rememberUpdatedState(isWide)
    val cutNow by rememberUpdatedState(cut)
    val shown = state.shownFor(items)
    val target = LocalRemoveTarget.current
    val isArranging = LocalArranging.current
    SideEffect {
        state.holds(items)
        state.shown = shown
        state.isArranging = isArranging
    }
    // A section among the page's others: a card can be carried out of it into another and in from one.
    val transfer = LocalCardTransfer.current?.takeIf { edit.isEditing }
    val zone = edit.zone
    DisposableEffect(state, transfer, zone) {
        state.transfer = transfer
        state.zone = zone
        if (transfer != null && zone != null) transfer.join(zone, state)
        onDispose { if (transfer != null && zone != null) transfer.leave(zone, state) }
    }
    // An empty section shows, in edit mode alone, where to put cards.
    val isEmpty = shown.isEmpty() && edit.isEditing && zone != null
    if (state.dragged != null) {
        edit.scroll?.let { page ->
            AutoScroll(
                scroll = page,
                pointer = { state.pointerInWindow },
                // The list rests under a finger over the edit bar, which lies past the list's foot.
                speed = { edge, fastest ->
                    if (target.isOver) 0f else page.speedAt(y = state.pointerInWindow.y, edge = edge, fastest = fastest)
                },
                scrollBy = { page.list.scrollBy(it) },
                onScrolled = state::follow,
            )
        }
        row?.let { own ->
            AutoScroll(
                scroll = own,
                pointer = { state.pointerInWindow },
                speed = { edge, fastest ->
                    val shown = own.bounds
                    val at = state.pointerInWindow.x
                    edgeSpeed(at = at, start = shown.left, end = shown.right, edge = edge, fastest = fastest)
                },
                scrollBy = { own.scroll.scrollBy(it) },
                onScrolled = state::follow,
            )
        }
    }
    val rest = cut?.let { items.drop(it.shown).toSet() }.orEmpty()
    val isClipped by remember(cut) { derivedStateOf { cut != null && cut.unfolded() < 1f } }
    val ground = Zuhause.colours.bg
    val clip = cut?.takeIf { isClipped }?.let { Modifier.clipToShadows(ground, it::softFoot, it::softShown) }
    Layout(
        content = {
            state.composedFor(shown, items).forEach { key ->
                val fade = cut?.takeIf { key in rest }?.let { it::restShown }
                key(key) {
                    GridItem(key = key, state = state, edit = edit, shape = shape, kind = kind, fade = fade) {
                        item(key)
                    }
                }
            }
            if (isEmpty) EmptySection(isSettled = state.isSettled, modifier = Modifier.layoutId(EMPTY))
        },
        modifier =
        modifier
            .then(clip ?: Modifier)
            .onGloballyPositioned { state.coordinates = it }
            .reorderGestures(state = state, edit = edit, isGripOnly = kind == GridKind.Holders),
        measurePolicy =
        remember(state, row, kind) {
            val spacing = if (kind == GridKind.Holders) Spacing.section else Spacing.item
            gridPolicy(state = state, row = row, spacing = spacing, cut = { cutNow }) { wide(it) }
        },
    )
}

// A card of the grid: it fades in when it comes after the first layout, and carries the shadow of a lifted card,
// which is drawn over the screen until it has settled. In edit mode it takes no touch itself, so that nothing on it
// acts; TalkBack offers its tap, its moves and taking it off instead. One set down on the edit bar fades away there.
// One that a grid cut short hides shows as far as [fade] says, as the grid unfolds.
@Composable
private fun <K : Any> GridItem(
    key: K,
    state: ReorderState<K>,
    edit: GridEdit<K>,
    shape: Shape,
    kind: GridKind,
    fade: (() -> Float)?,
    content: @Composable () -> Unit,
) {
    // A card set down here from another section shows at once, where it was let go.
    val appear = remember { Animatable(if (state.isSettled && !state.isArriving(key)) 0f else 1f) }
    LaunchedEffect(appear) { appear.animateTo(1f, Motion.fadeAfterMove()) }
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
            .graphicsLayer { alpha = appear.value * state.shownOf(key) * (fade?.invoke() ?: 1f) }
            .lifted(isLifted = key == state.dragged, shape = shape)
            .then(semantics),
    ) {
        content()
        if (edit.isEditing && kind != GridKind.Holders) Box(Modifier.matchParentSize().then(blockTouches))
    }
}

// Rows of cards as [ReorderGrid] lays them out, [spacing] apart, or the one row of [ReorderRow]; each card is drawn
// where the state says, on its way to its place. A card of another section carried over the grid takes a place it does
// not draw, and one carried out of it is drawn where it is, with no place. An empty section is the place to put cards.
// A grid [cut] short ends under the row of the last card it shows, and grows to the rest as it unfolds.
@Suppress("LongMethod") // One grid's measure: the cards, the one carried, a visitor's place, an empty section, a cut.
private fun <K : Any> gridPolicy(
    state: ReorderState<K>,
    row: GridRow?,
    spacing: Dp,
    cut: () -> GridCut?,
    isWide: (K) -> Boolean,
): MeasurePolicy =
    MeasurePolicy { measurables, constraints ->
        val gap = spacing.roundToPx()
        val byKey = measurables.associateBy { it.layoutId }
        val empty = byKey[EMPTY]
        val order = state.shown.filter { it in byKey || state.visitorOf(it) != null }
        val carried = (state.dragged ?: state.taken)?.takeIf { it !in order && it in byKey }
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
        val wide =
            order.associateWith { key ->
                row == null && (metrics.columns == 1 || (state.visitorOf(key)?.isWide ?: isWide(key)))
            }
        val placeables = HashMap<K, Placeable>()
        order.filter { wide.getValue(it) && it in byKey }.forEach { key ->
            placeables[key] = byKey.getValue(key).measure(Constraints(minWidth = width, maxWidth = width))
        }
        val heights =
            order.associateWith { key ->
                state.visitorOf(key)?.size?.height
                    ?: placeables[key]?.height
                    ?: byKey.getValue(key).minIntrinsicHeight(metrics.column)
            }
        val slots = slotsOf(order = order, isWide = wide::getValue, heightOf = heights::getValue, metrics = metrics)
        // The card carried away keeps its height and its width among the grid's, should it come back.
        val carriedSize = carried?.let { mapOf(it to state.carriedSize.height) }.orEmpty()
        val carriedWide = carried?.let { mapOf(it to state.isCarriedWide) }.orEmpty()
        val layout =
            GridLayout(metrics = metrics, slots = slots, heights = heights + carriedSize, wide = wide + carriedWide)
        order.filter { !wide.getValue(it) && it in byKey }.forEach { key ->
            val slot = slots.getValue(key)
            placeables[key] = byKey.getValue(key).measure(Constraints.fixed(width = slot.width, height = slot.height))
        }
        val carriedPlace = state.carriedPlace()
        val drawnCarried =
            carried?.let { byKey.getValue(it).measure(Constraints.fixed(carriedPlace.width, carriedPlace.height)) }
        val drawnEmpty = empty?.measure(Constraints(minWidth = width, maxWidth = width))
        state.measured(layout)
        val whole = state.heightOf(drawnEmpty?.height ?: layout.height)
        val shortBy = cut()?.takeIf { it.shown in 1 until order.size }
        val unfolded = shortBy?.unfolded?.invoke() ?: 1f
        val height =
            shortBy?.let {
                val end = slots.getValue(order[it.shown - 1]).bottom
                val shown = end + ((whole - end) * unfolded).roundToInt()
                val fade = Sizes.scrollFade.toPx()
                // The foot fades from just above it, but never over the cards the grid shows cut short, and the less,
                // the less is left under it to grow to, so that the grid comes whole without a jump.
                it.softFrom = maxOf((end + gap).toFloat(), shown - fade)
                it.softShown = ((whole - shown) / fade).coerceAtMost(1f)
                shown
            } ?: whole
        layout(width, height) {
            order.forEachIndexed { index, key ->
                if (shortBy != null && index >= shortBy.shown && unfolded == 0f) return@forEachIndexed
                val position = state.placeOf(key, slots.getValue(key).topLeft)
                placeables[key]?.place(position, zIndex = if (key == state.lifted) 1f else 0f)
            }
            drawnCarried?.place(carriedPlace.topLeft, zIndex = 1f)
            drawnEmpty?.place(0, 0)
        }
    }

// The place to put cards in a section that holds none, in edit mode: a quiet face as tall as a scene's tile, which
// says so. Coming after the grid's first layout, as edit mode comes or a section's last card goes, it fades in once
// the grid has grown or shrunk to it.
@Composable
private fun EmptySection(isSettled: Boolean, modifier: Modifier) {
    val appear = remember { Animatable(if (isSettled) 0f else 1f) }
    LaunchedEffect(appear) { appear.animateTo(1f, Motion.fadeAfterMove()) }
    Box(
        modifier =
        modifier
            .graphicsLayer { alpha = appear.value }
            .fillMaxWidth()
            .height(Sizes.tileScene)
            .background(Zuhause.colours.surfaceOff, RoundedCornerShape(concentric(Radii.card))),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = stringResource(R.string.edit_empty_section),
            style = Zuhause.type.label,
            colour = Zuhause.colours.textSecondary,
        )
    }
}

// The layout id of an empty section's place to put cards.
private const val EMPTY = "empty"

// In edit mode a card's own controls stay still: this cover takes every touch that lands on the card.
private val blockTouches =
    Modifier.pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) awaitPointerEvent()
        }
    }
