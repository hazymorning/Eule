@file:Suppress("MatchingDeclarationName") // The specification names the file of the move after the gesture.

package io.github.hazymorning.zuhause.design.component

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridItemScope
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.Timing
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Moving cards, room cards and room tiles in edit mode (components 0.3.3, 0.3.7). [pickedUp] is the
 * key of the item a still touch picked up, [slot] the index in the shown order where it will land
 * and [offset] the finger's offset from where it was picked up; read them in the layout and draw
 * phases. A container lays its items out in [shown] order, so its neighbours make room.
 */
@Stable
public class MoveState internal constructor(private val container: MoveContainer) {
    public var pickedUp: Any? by mutableStateOf(null)
        private set

    public var slot: Int? by mutableStateOf(null)
        private set

    public var offset: Offset by mutableStateOf(Offset.Zero)
        private set

    internal var rules: MoveRules = MoveRules()

    private val items = mutableStateMapOf<Any, LayoutCoordinates>()
    private var area: LayoutCoordinates? = null
    private var origin = Rect.Zero
    private var firstSlot: Int? = null
    private var candidate: Int? = null
    private var dwell: Job? = null
    private var edges: Job? = null

    /** The finger's place in the container. */
    internal val finger: Offset get() = origin.center + offset

    /** The container's own bounds. */
    internal val viewport: Rect get() = area?.let { Rect(Offset.Zero, it.size.toSize()) } ?: Rect.Zero

    internal val isVertical: Boolean get() = container.isVertical

    /** Where the item of [key] lies in the container, while both are laid out. */
    public fun boundsOf(key: Any): Rect? {
        val area = area?.takeIf { it.isAttached }
        val item = items[key]?.takeIf { it.isAttached }
        return if (area == null || item == null) null else area.localBoundingBoxOf(item, clipBounds = false)
    }

    /** [items] (keyed by [key]) in the order shown now: the picked-up item moved to its slot. */
    public fun <T> shown(items: List<T>, key: (T) -> Any): List<T> {
        val moved = items.indexOfFirst { key(it) == pickedUp }
        val at = slot
        return if (moved < 0 || at == null) {
            items
        } else {
            items.toMutableList().apply {
                val item = removeAt(moved)
                add(at.coerceIn(minimumValue = 0, maximumValue = size), item)
            }
        }
    }

    internal fun attach(coordinates: LayoutCoordinates) {
        area = coordinates
    }

    internal fun register(key: Any, coordinates: LayoutCoordinates?) {
        if (coordinates == null) items.remove(key) else items[key] = coordinates
    }

    /** Picks up the movable item under [at], if there is one, and follows the edges in [scope]. */
    internal fun pickUp(at: Offset, scope: CoroutineScope, edgeBands: MoveEdges): Boolean {
        val key = items.keys.firstOrNull { key -> boundsOf(key)?.contains(at) == true && rules.canMove(key) }
        val bounds = key?.let(::boundsOf)
        if (key != null && bounds != null) {
            origin = bounds
            pickedUp = key
            offset = Offset.Zero
            firstSlot = rules.slotAt(key, bounds.center)
            slot = firstSlot
            candidate = firstSlot
            edges = scope.launch { followEdges(edgeBands, Timing.rowTurnDwell.inWholeNanoseconds) }
        }
        return pickedUp != null
    }

    /** Moves the picked-up item by [amount]; its slot follows after `Timing.dropSlotDwell`. */
    internal fun follow(scope: CoroutineScope, amount: Offset, onSlot: () -> Unit) {
        val key = pickedUp ?: return
        offset += amount
        val next = rules.slotAt(key, origin.center + offset)
        if (next != null && next != candidate) {
            candidate = next
            dwell?.cancel()
            dwell =
                scope.launch {
                    delay(Timing.dropSlotDwell)
                    if (slot != next) {
                        container.keepPosition()
                        slot = next
                        onSlot()
                    }
                }
        }
    }

    /** Shows the item of [key] picked up, at [slot] and moved by [by]: a still for the catalog. */
    internal fun still(key: Any, slot: Int, by: Offset) {
        origin = boundsOf(key) ?: return
        pickedUp = key
        firstSlot = slot
        container.keepPosition()
        this.slot = slot
        offset = by
    }

    /** Ends the move: with [isDrop], a slot other than its own goes to `onDrop`. */
    internal fun end(isDrop: Boolean) {
        val key = pickedUp ?: return
        val to = slot
        dwell?.cancel()
        edges?.cancel()
        pickedUp = null
        slot = null
        offset = Offset.Zero
        if (isDrop && to != null && to != firstSlot) rules.onDrop(key, to)
    }

    /** Where the picked-up item of [key] is drawn, relative to where it is laid out now. */
    internal fun drawnOffset(key: Any): Offset = boundsOf(key)?.let { origin.topLeft + offset - it.topLeft } ?: offset

    internal suspend fun scrollBy(px: Float) {
        container.scrollBy(px)
    }

    internal suspend fun turn(forward: Boolean) {
        container.turn(forward)
    }
}

/**
 * A move in a grid (the card grids, All rooms): [canMove] says which keys can be picked up, [slotAt]
 * is the slot rule (the index in the shown order where the item of a key would land with its centre
 * at a point in the grid, or null where it would not land), and [onDrop] stores a drop on another
 * slot.
 */
@Composable
public fun rememberMoveState(
    list: LazyGridState,
    canMove: (key: Any) -> Boolean,
    slotAt: (key: Any, centre: Offset) -> Int?,
    onDrop: (key: Any, slot: Int) -> Unit,
): MoveState =
    remember(list) { MoveState(gridMoveContainer(list)) }
        .withRules(canMove = canMove, slotAt = slotAt, onDrop = onDrop)

/** As the grid's overload, for the room row (a `LazyRow`, which turns by one card) or a vertical list. */
@Composable
public fun rememberMoveState(
    list: LazyListState,
    canMove: (key: Any) -> Boolean,
    slotAt: (key: Any, centre: Offset) -> Int?,
    onDrop: (key: Any, slot: Int) -> Unit,
): MoveState =
    remember(list) { MoveState(listMoveContainer(list)) }
        .withRules(canMove = canMove, slotAt = slotAt, onDrop = onDrop)

@Composable
private fun MoveState.withRules(
    canMove: (Any) -> Boolean,
    slotAt: (Any, Offset) -> Int?,
    onDrop: (Any, Int) -> Unit,
): MoveState {
    val currentCanMove by rememberUpdatedState(canMove)
    val currentSlotAt by rememberUpdatedState(slotAt)
    val currentOnDrop by rememberUpdatedState(onDrop)
    rules =
        remember {
            MoveRules(
                canMove = { currentCanMove(it) },
                slotAt = { key, centre -> currentSlotAt(key, centre) },
                onDrop = { key, to -> currentOnDrop(key, to) },
            )
        }
    return this
}

/**
 * On the lazy container: while [isEditing], a still touch for the long-press time on a movable item
 * picks it up (`Haptics.dragStart`), the item follows the finger, its slot moves after
 * `Timing.dropSlotDwell` (`Haptics.dragSlot`), a vertical list scrolls inside `Sizes.dragScrollZone`
 * at up to `Sizes.dragScrollSpeed` and the room row turns by one card after `Timing.rowTurnDwell`
 * inside `Sizes.rowTurnZone`. The release drops it (`Haptics.dragDrop`); a back gesture or a second
 * finger cancels the move and stores nothing.
 */
public fun Modifier.move(state: MoveState, isEditing: Boolean): Modifier =
    composed {
        val view = LocalView.current
        val scope = rememberCoroutineScope()
        val edges =
            with(LocalDensity.current) {
                MoveEdges(
                    scroll = Sizes.dragScrollZone.toPx(),
                    speed = Sizes.dragScrollSpeed.toPx(),
                    turn = Sizes.rowTurnZone.toPx(),
                )
            }
        BackHandler(enabled = state.pickedUp != null) { state.end(isDrop = false) }
        val gestures =
            if (isEditing) {
                val drag =
                    Modifier.pointerInput(state) {
                        detectMove(
                            state = state,
                            onPickUp = { at ->
                                val isPickedUp = state.pickUp(at = at, scope = scope, edgeBands = edges)
                                if (isPickedUp) Haptics.dragStart.play(view)
                            },
                            onSlot = { Haptics.dragSlot.play(view) },
                            onDrop = { Haptics.dragDrop.play(view) },
                            scope = scope,
                        )
                    }
                drag.then(Modifier.pointerInput(state) { cancelOnSecondPointer(state) })
            } else {
                Modifier
            }
        onPlaced { state.attach(it) }.then(gestures)
    }

// The stock drag after a long press, handed to the state.
private suspend fun PointerInputScope.detectMove(
    state: MoveState,
    onPickUp: (Offset) -> Unit,
    onSlot: () -> Unit,
    onDrop: () -> Unit,
    scope: CoroutineScope,
) {
    detectDragGesturesAfterLongPress(
        onDragStart = { at -> onPickUp(at) },
        onDragEnd = {
            if (state.pickedUp != null) onDrop()
            state.end(isDrop = true)
        },
        onDragCancel = { state.end(isDrop = false) },
    ) { change, amount ->
        if (state.pickedUp != null) {
            change.consume()
            state.follow(scope = scope, amount = amount, onSlot = onSlot)
        }
    }
}

// A second finger cancels the move; it is seen before the drag detector sees it.
private suspend fun PointerInputScope.cancelOnSecondPointer(state: MoveState) {
    awaitEachGesture {
        do {
            val event = awaitPointerEvent(PointerEventPass.Initial)
            if (event.changes.count { it.pressed } > 1) state.end(isDrop = false)
        } while (event.changes.any { it.pressed })
    }
}

/**
 * On each item of a grid with [Modifier.move], keyed by [key] in [scope]: neighbours make room with
 * `Motion.reorder`; the picked-up item is drawn at the finger, above the rest, with the picked-up
 * appearance (over `Motion.lift`), and its drop slot, a dashed outline of [radius] at
 * `Sizes.editScale`, stands where it will land.
 */
public fun Modifier.moving(state: MoveState, key: Any, radius: Dp, scope: LazyGridItemScope): Modifier =
    with(scope) { this@moving.animateItem(placementSpec = if (state.pickedUp == key) null else Motion.reorder()) }
        .movingItem(state = state, key = key, radius = radius)

/** As the grid's overload, for an item of a `LazyRow` or `LazyColumn`. */
public fun Modifier.moving(state: MoveState, key: Any, radius: Dp, scope: LazyItemScope): Modifier =
    with(scope) { this@moving.animateItem(placementSpec = if (state.pickedUp == key) null else Motion.reorder()) }
        .movingItem(state = state, key = key, radius = radius)

private fun Modifier.movingItem(state: MoveState, key: Any, radius: Dp): Modifier =
    composed {
        DisposableEffect(key1 = state, key2 = key) { onDispose { state.register(key = key, coordinates = null) } }
        val outline = AppTheme.palette.outline
        val isPickedUp = state.pickedUp == key
        val picked =
            if (isPickedUp) {
                val slot =
                    Modifier.drawBehind {
                        scale(Sizes.editScale) {
                            drawOutline(colour = outline, stroke = Strokes.dropSlot, radius = radius)
                        }
                    }
                val finger =
                    Modifier.graphicsLayer {
                        val drawn = state.drawnOffset(key)
                        translationX = drawn.x
                        translationY = drawn.y
                    }
                Modifier.zIndex(1f).then(slot).then(finger)
            } else {
                Modifier
            }
        onPlaced { state.register(key = key, coordinates = it) }
            .then(picked)
            .editAppearance(isEditing = false, isHidden = false, isPickedUp = isPickedUp, radius = radius)
    }

/**
 * The card rule of the slot (components 0.3.7) for items of one size, [keys] in the shown order: the
 * item under [centre], then before it if the centre lies in its first half in reading order
 * (mirrored with [isRtl]), else after it. Null where the centre lies over no other item.
 */
public fun MoveState.cardSlot(keys: List<Any>, key: Any, centre: Offset, isRtl: Boolean): Int? {
    val others = keys - key
    val under = others.indexOfFirst { other -> boundsOf(other)?.contains(centre) == true }
    val bounds = others.getOrNull(under)?.let(::boundsOf)
    return bounds?.let { if (centre.x < it.center.x != isRtl) under else under + 1 }
}
