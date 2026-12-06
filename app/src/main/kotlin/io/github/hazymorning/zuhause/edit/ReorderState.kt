package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toRect
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The cards of one grid and the one being moved: it follows the finger, the others make room for it where it would
 * land, and once set down it settles into its place. Every place change of a card slides on a short spring. Where the
 * grid is a section of a page among others ([transfer]), a card can be carried out of it into another: carried over
 * that one, it leaves a gap here that the others close, and there one opens where it would land ([visit]); set down
 * there, it is handed over ([handOver]) and slides into its new place from where it was let go ([arrivals]).
 */
@Stable
internal class ReorderState<K : Any>(private val scope: CoroutineScope) {
    /** The card being moved; null while none is. */
    var dragged: K? by mutableStateOf(null)
        private set

    /** The card drawn above the others: the one being moved, until it has settled or gone. */
    var lifted: K? by mutableStateOf(null)
        private set

    /** The cards as the screen gives them, and as shown, both as of the last composition. */
    var items: List<K> = emptyList()
    var shown: List<K> = emptyList()
    var coordinates: LayoutCoordinates? = null

    /** The page's sections among which a card can be carried, and the one this grid is; null where it is alone. */
    var transfer: CardTransfer? = null
    var zone: Any? = null

    /** Whether the grid has been laid out once: a card that comes later fades in. */
    var isSettled: Boolean = false
        private set

    /**
     * Whether the page's sections are coming to new places at a stroke ([LocalArranging]): the grid then takes its
     * height at once, as the sections slide.
     */
    var isArranging: Boolean = false

    /** The pointer of the move in the window: where the list scrolls under it. */
    var pointerInWindow: Offset = Offset.Zero
        private set

    /** The middle of the card being moved, in the window: where the card is, as on the edit bar. */
    var middleInWindow: Offset = Offset.Zero
        private set

    /**
     * The card set down on the edit bar, which fades away there, or handed to another section, which shows it there;
     * either shows here no more once it is gone from the grid.
     */
    var taken: K? by mutableStateOf(null)
        private set

    /** The section the card being moved is carried over, other than this grid's; null while it is over its own. */
    var away: Any? by mutableStateOf(null)
        private set

    // A card of another section carried over this one: its size, and the order this grid would have with it.
    private var visitor: Visitor<K>? by mutableStateOf(null)

    // Cards set down here from another section, by where in the grid they were let go, until they have their place.
    private val arrivals = mutableMapOf<K, IntOffset>()

    // How much of the lifted card shows: less over the edit bar, and none once it has faded away there.
    private val fade = Animatable(1f)
    private var isLeaving = false
    private var order: List<K> by mutableStateOf(emptyList())
    private var draggedAt: Offset by mutableStateOf(Offset.Zero)
    private var draggedSize = IntSize.Zero
    private var isDraggedWide = false
    private var dropped: List<K>? by mutableStateOf(null)
    private var droppedFrom: List<K> = emptyList()
    private var origin: List<K> = emptyList()
    private var grab = Offset.Zero
    private var isFree = false
    private var layout: GridLayout<K>? = null
    private val positions = mutableMapOf<K, Animatable<IntOffset, AnimationVector2D>>()
    private val targets = mutableMapOf<K, IntOffset>()
    private var height: Animatable<Float, AnimationVector1D>? = null
    private var heightTarget = 0

    /**
     * The cards that take a place for [items]: the order of a move under way, without the card while it is carried
     * over another section and with one of another section carried over this one, or the order just set down until it
     * applies.
     */
    fun shownFor(items: List<K>): List<K> {
        val set = dropped
        val own =
            when {
                dragged != null -> if (away != null) order.filter { it != dragged } else order
                set != null && items == droppedFrom -> set
                else -> items
            }
        return visitor?.takeIf { !it.isLanded || it.key !in items }?.order ?: own
    }

    /**
     * The cards to compose for [shown] of [items]: those that take a place, but a visitor that is not among them yet,
     * and the card carried away, which is drawn where it is.
     */
    fun composedFor(shown: List<K>, items: List<K>): List<K> {
        val guest = visitor?.key?.takeIf { it !in items }
        val carried = (dragged ?: taken)?.takeIf { it !in shown }
        return shown.filter { it != guest } + listOfNotNull(carried)
    }

    /** The visitor's width, height and whether it takes a row of its own, for [key]; null for any other card. */
    fun visitorOf(key: K): Visitor<K>? = visitor?.takeIf { it.key == key }

    /**
     * Whether [key] was set down here from another section and has not settled yet: it shows at once, without a fade.
     */
    fun isArriving(key: K): Boolean = key in arrivals

    /** The size of the card being moved, and whether it takes a row of its own, as it was picked up. */
    val carriedSize: IntSize get() = draggedSize
    val isCarriedWide: Boolean get() = isDraggedWide

    fun measured(layout: GridLayout<K>) {
        this.layout = layout
        isSettled = true
        val keep = layout.slots.keys + listOfNotNull(dragged, taken)
        positions.keys.retainAll(keep)
        targets.keys.retainAll(keep)
    }

    /** Whether [inWindow] lies in this grid as it shows in the window. */
    fun holds(inWindow: Offset): Boolean =
        coordinates?.takeIf { it.isAttached }?.boundsInWindow()?.contains(inWindow) == true

    /**
     * The card whose [area], by default its place, holds [position], such as the square of its edit badge: the last
     * laid out, which lies on top.
     */
    fun itemAt(position: Offset, area: (Rect) -> Rect = { it }): K? =
        layout?.run { slots.entries.lastOrNull { it.key in items && area(it.value.toRect()).contains(position) }?.key }

    /** Whether [position] lies in the corner of [key] where its grip is in edit mode, [zone] wide and [height] tall. */
    fun isOnGrip(key: K, position: Offset, zone: Float, height: Float = zone): Boolean {
        val slot = layout?.run { slots[key] }
        return slot != null && position.x >= slot.right - zone && position.y <= slot.top + height
    }

    /**
     * How much of [key] shows, from 0 to 1: all of it, but for the card held over the edit bar, which the bar shows
     * through, and the one that fades away there.
     */
    fun shownOf(key: K): Float = if (key == lifted || key == taken) fade.value else 1f

    /**
     * Where [key] is drawn: under the finger while it moves, and where it was let go on the edit bar or over another
     * section, else on its way to [target], its place; a card set down here from another section starts where it
     * was let go.
     */
    fun placeOf(key: K, target: IntOffset): IntOffset {
        if (key == dragged || key == taken) return draggedAt.round()
        val position = positions.getOrPut(key) { Animatable(arrivals.remove(key) ?: target, IntOffset.VectorConverter) }
        if (targets[key] != target) {
            targets[key] = target
            scope.launch {
                try {
                    position.animateTo(target, Motion.slide)
                } finally {
                    if (lifted == key && dragged != key) lifted = null
                }
            }
        }
        return position.value
    }

    /**
     * How tall the grid is drawn for [target], the height its cards' places make it: on its way there as the cards
     * move to their places ([placeOf]), with them, so that what lies under the grid follows them rather than jumping
     * ahead; at once the first time, and while the page's sections are arranged at a stroke ([isArranging]).
     */
    fun heightOf(target: Int): Int {
        val drawn = height ?: Animatable(target.toFloat()).also { height = it }
        val isNew = heightTarget != target
        heightTarget = target
        if (isArranging) {
            if (isNew || drawn.value != target.toFloat()) {
                scope.launch(start = CoroutineStart.UNDISPATCHED) { drawn.snapTo(target.toFloat()) }
            }
            return target
        }
        if (isNew) scope.launch { drawn.animateTo(target.toFloat(), Motion.move()) }
        return drawn.value.roundToInt()
    }

    /** Where the card carried away is drawn and how large it is: under the finger, as large as when picked up. */
    fun carriedPlace(): IntRect = IntRect(draggedAt.round(), draggedSize)

    /**
     * Picks [key] up under a finger [at] a place in the grid. A card that [isFree] may leave the grid upwards and
     * downwards, as one does on its way to the edit bar or another section; any other stays within it.
     */
    fun pickUp(key: K, at: Offset, isFree: Boolean) {
        val layout = layout ?: return
        val slot = layout.slots[key] ?: return
        this.isFree = isFree
        taken = null
        away = null
        origin = shown
        order = shown
        droppedFrom = items
        dropped = null
        grab = at - slot.topLeft.toOffset()
        draggedAt = slot.topLeft.toOffset()
        draggedSize = slot.size
        isDraggedWide = layout.wide[key] == true
        pointerInWindow = coordinates?.localToWindow(at) ?: at
        middleInWindow = slot.center.toOffset().let { coordinates?.localToWindow(it) ?: it }
        isLeaving = false
        scope.launch(start = CoroutineStart.UNDISPATCHED) { fade.snapTo(1f) }
        dragged = key
        lifted = key
    }

    /**
     * The finger is at [at] in the grid: the card follows, within the grid's sides and, unless it is free, within its
     * top and bottom, and the others make room where it lands; carried over another section, it shows there where it
     * would land instead.
     */
    fun dragTo(at: Offset) {
        val key = dragged
        val layout = layout
        if (key == null || layout == null) return
        pointerInWindow = coordinates?.localToWindow(at) ?: at
        val right = (layout.metrics.width - draggedSize.width).toFloat().coerceAtLeast(0f)
        val bottom = (layout.height - draggedSize.height).toFloat().coerceAtLeast(0f)
        draggedAt =
            Offset(
                x = (at.x - grab.x).let { if (isFree) it else it.coerceIn(minimumValue = 0f, maximumValue = right) },
                y = (at.y - grab.y).let { if (isFree) it else it.coerceIn(minimumValue = 0f, maximumValue = bottom) },
            )
        val centre = draggedAt + Offset(draggedSize.width / 2f, draggedSize.height / 2f)
        middleInWindow = coordinates?.localToWindow(centre) ?: centre
        val over = transfer?.takeIf { zone != null }?.over(checkNotNull(zone), middleInWindow)
        away = over?.first
        transfer?.clear(kept = over?.second)
        if (over != null) {
            over.second.visit(key, draggedSize, isDraggedWide, middleInWindow)
        } else {
            order = landing(order = order, key = key, centre = centre, layout = layout)
        }
    }

    /** The card being moved is over the edit bar, or no more: while it is, it shows as what letting go takes off. */
    fun leave(isOver: Boolean) {
        if (isOver == isLeaving) return
        isLeaving = isOver
        scope.launch { fade.animateTo(if (isOver) Alphas.leaving else 1f, Motion.state()) }
    }

    /** The list scrolled under a still finger: the card stays under it. */
    fun follow() {
        coordinates?.takeIf { it.isAttached }?.let { dragTo(it.windowToLocal(pointerInWindow)) }
    }

    /** Sets the card down where it is: the cards it now lies between, before and after, or null if it stayed. */
    fun drop(): Pair<K?, K?>? {
        val key = dragged ?: return null
        leave(isOver = false)
        settle(key)
        dropped = order
        dragged = null
        val index = order.indexOf(key)
        return if (order == origin) null else order.getOrNull(index + 1) to order.getOrNull(index - 1)
    }

    /**
     * The card was set down over another section ([away]): it is handed over to that section's grid, which keeps the
     * place it showed for it, and stays drawn here where it was let go until it is gone from this grid. The section
     * and the cards it lands between there, before and after; null where that grid is gone.
     */
    fun handOver(): Handover? {
        val key = dragged ?: return null
        val zone = away ?: return null
        val grid = transfer?.gridOf(zone) ?: return null
        val at = coordinates?.localToWindow(draggedAt) ?: draggedAt
        val (before, after) = grid.land(key, at) ?: return null
        taken = key
        dropped = order - key
        droppedFrom = items
        dragged = null
        away = null
        scope.launch {
            // Where nothing came of it, the card goes back to its place here.
            delay(Timing.handover)
            if (taken == key && key in items) {
                taken = null
                dropped = null
                lifted = key
                settle(key)
                grid.unvisit()
            }
        }
        return Handover(zone = zone, before = before, after = after)
    }

    /** The grid now holds [items]: a card taken off or handed over that has gone from them may show again later. */
    fun holds(items: List<K>) {
        this.items = items
        val guest = visitor
        if (guest != null && guest.isLanded && guest.key in items) visitor = null
        if (taken != null && taken !in items) {
            if (lifted == taken) lifted = null
            taken = null
        }
    }

    /**
     * The card was set down on the edit bar: it fades away where it was let go as the others close up behind it, in
     * the one motion, and once it has, it is gone ([onGone]).
     */
    fun take(onGone: () -> Unit) {
        val key = dragged ?: return
        taken = key
        dropped = order - key
        droppedFrom = items
        dragged = null
        scope.launch {
            try {
                fade.animateTo(0f, Motion.fade())
            } finally {
                if (lifted == key) lifted = null
                onGone()
            }
        }
    }

    /** The move broke off: the card goes back to where it was. */
    fun cancel() {
        val key = dragged ?: return
        leave(isOver = false)
        settle(key)
        order = origin
        away = null
        transfer?.clear()
        dragged = null
    }

    /**
     * A card of another section ([key], of [size], taking a row of its own where [isWide]) is carried over this grid
     * with its middle at [middle] in the window: a place opens for it where it would land.
     */
    fun visit(key: Any, size: IntSize, isWide: Boolean, middle: Offset) {
        val layout = layout ?: return
        @Suppress("UNCHECKED_CAST") // The sections of a page hold cards of the one kind.
        val guest = key as K
        val local = coordinates?.windowToLocal(middle) ?: middle
        val others = (visitor?.order ?: items) - guest
        val heights = { item: K -> if (item == guest) size.height else layout.heights[item] ?: size.height }
        val wides = { item: K ->
            if (item == guest) isWide || layout.metrics.columns == 1 else layout.wide[item] == true
        }
        val best =
            (0..others.size)
                .map { others.take(it) + guest + others.drop(it) }
                .minBy { candidate ->
                    val slot = slotsOf(candidate, wides, heights, layout.metrics).getValue(guest)
                    (slot.center.toOffset() - local).getDistance()
                }
        visitor = Visitor(key = guest, size = size, isWide = isWide, order = best)
    }

    /** No card of another section is carried over this grid any more, nor about to land in it. */
    fun unvisit() {
        visitor = null
    }

    // The card [key] of another section was let go over this grid at [inWindow]: it keeps the place shown for it
    // until it has come, slides into it from where it was let go, and lands between these cards, before and after.
    private fun land(key: Any, inWindow: Offset): Pair<K?, K?>? {
        val guest = visitor?.takeIf { it.key == key } ?: return null
        arrivals[guest.key] = (coordinates?.windowToLocal(inWindow) ?: inWindow).round()
        visitor = guest.copy(isLanded = true)
        val index = guest.order.indexOf(guest.key)
        return guest.order.getOrNull(index + 1) to guest.order.getOrNull(index - 1)
    }

    // The card slides from where it was let go to its place, from the next layout on.
    private fun settle(key: K) {
        val from = draggedAt.round()
        val position = positions.getOrPut(key) { Animatable(from, IntOffset.VectorConverter) }
        targets.remove(key)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { position.snapTo(from) }
    }
}

/** A card of another section carried over a grid: its [size], whether it [isWide], the grid's [order] with it. */
internal data class Visitor<K>(
    val key: K,
    val size: IntSize,
    val isWide: Boolean,
    val order: List<K>,
    val isLanded: Boolean = false,
)

/** Where a card handed to another section lands: the section, and the cards it lies between there. */
internal data class Handover(val zone: Any, val before: Any?, val after: Any?)

// [order] with [key] where its centre would lie nearest to [centre]; it changes only when that is clearly nearer than
// where the card is now, so that a finger on a border does not swing the others to and fro.
private fun <K : Any> landing(order: List<K>, key: K, centre: Offset, layout: GridLayout<K>): List<K> {
    val others = order - key
    val distance = { candidate: List<K> ->
        val slot = layout.slotsFor(candidate).getValue(key)
        (slot.center.toOffset() - centre).getDistance()
    }
    val best =
        (0..others.size)
            .map { others.take(it) + key + others.drop(it) }
            .minBy(distance)
    return if (best != order && distance(best) + layout.metrics.gap < distance(order)) best else order
}
