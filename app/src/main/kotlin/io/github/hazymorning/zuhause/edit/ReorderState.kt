package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector2D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toRect
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/**
 * The cards of one grid and the one being moved: it follows the finger, the others make room for it where it would
 * land, and once set down it settles into its place. Every place change of a card slides on a short spring.
 */
@Stable
internal class ReorderState<K : Any>(private val scope: CoroutineScope) {
    /** The card being moved; null while none is. */
    var dragged: K? by mutableStateOf(null)
        private set

    /** The card drawn above the others: the one being moved, until it has settled. */
    var lifted: K? by mutableStateOf(null)
        private set

    /** The cards as the screen gives them, and as shown, both as of the last composition. */
    var items: List<K> = emptyList()
    var shown: List<K> = emptyList()
    var coordinates: LayoutCoordinates? = null

    /** Whether the grid has been laid out once: a card that comes later fades in. */
    var isSettled: Boolean = false
        private set

    /** The pointer of the move in the window: where the list scrolls under it. */
    var pointerInWindow: Offset = Offset.Zero
        private set

    /** The middle of the card being moved, in the window: where the card is, as on the edit bar. */
    var middleInWindow: Offset = Offset.Zero
        private set

    /** The card set down on the edit bar, which fades away there and shows no more until it is gone from the grid. */
    var taken: K? by mutableStateOf(null)
        private set

    // How much of the lifted card shows: less over the edit bar, and none once it has faded away there.
    private val fade = Animatable(1f)
    private var isLeaving = false
    private var order: List<K> by mutableStateOf(emptyList())
    private var draggedAt: Offset by mutableStateOf(Offset.Zero)
    private var dropped: List<K>? by mutableStateOf(null)
    private var droppedFrom: List<K> = emptyList()
    private var origin: List<K> = emptyList()
    private var grab = Offset.Zero
    private var isFree = false
    private var layout: GridLayout<K>? = null
    private val positions = mutableMapOf<K, Animatable<IntOffset, AnimationVector2D>>()
    private val targets = mutableMapOf<K, IntOffset>()

    /** The cards to show for [items]: the order of a move under way, or of one just set down until it applies. */
    fun shownFor(items: List<K>): List<K> {
        val set = dropped
        return when {
            dragged != null -> order
            set != null && items == droppedFrom -> set
            else -> items
        }
    }

    fun measured(layout: GridLayout<K>) {
        this.layout = layout
        isSettled = true
        positions.keys.retainAll(layout.slots.keys)
        targets.keys.retainAll(layout.slots.keys)
    }

    /**
     * The card whose [area], by default its place, holds [position], such as the square of its edit badge: the last
     * laid out, which lies on top.
     */
    fun itemAt(position: Offset, area: (Rect) -> Rect = { it }): K? =
        layout?.run { slots.entries.lastOrNull { area(it.value.toRect()).contains(position) }?.key }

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
     * Where [key] is drawn: under the finger while it moves, and where it was let go on the edit bar, else on its way
     * to [target], its place.
     */
    fun placeOf(key: K, target: IntOffset): IntOffset {
        if (key == dragged || key == taken) return draggedAt.round()
        val position = positions.getOrPut(key) { Animatable(target, IntOffset.VectorConverter) }
        if (targets[key] != target) {
            targets[key] = target
            scope.launch {
                try {
                    position.animateTo(target, Motion.reorder())
                } finally {
                    if (lifted == key && dragged != key) lifted = null
                }
            }
        }
        return position.value
    }

    /**
     * Picks [key] up under a finger [at] a place in the grid. A card that [isFree] may leave the grid upwards and
     * downwards, as one does on its way to the edit bar; any other stays within it.
     */
    fun pickUp(key: K, at: Offset, isFree: Boolean) {
        val slot = layout?.run { slots[key] } ?: return
        this.isFree = isFree
        taken = null
        origin = shown
        order = shown
        droppedFrom = items
        dropped = null
        grab = at - slot.topLeft.toOffset()
        draggedAt = slot.topLeft.toOffset()
        pointerInWindow = coordinates?.localToWindow(at) ?: at
        middleInWindow = slot.center.toOffset().let { coordinates?.localToWindow(it) ?: it }
        isLeaving = false
        scope.launch(start = CoroutineStart.UNDISPATCHED) { fade.snapTo(1f) }
        dragged = key
        lifted = key
    }

    /**
     * The finger is at [at] in the grid: the card follows, within the grid's sides and, unless it is free, within its
     * top and bottom, and the others make room where it lands.
     */
    fun dragTo(at: Offset) {
        val key = dragged
        val layout = layout
        val slot = layout?.run { slots[key] }
        if (key == null || slot == null) return
        pointerInWindow = coordinates?.localToWindow(at) ?: at
        val right = (layout.metrics.width - slot.width).toFloat().coerceAtLeast(0f)
        val bottom = (layout.height - slot.height).toFloat().coerceAtLeast(0f)
        draggedAt =
            Offset(
                x = (at.x - grab.x).coerceIn(minimumValue = 0f, maximumValue = right),
                y = (at.y - grab.y).let { if (isFree) it else it.coerceIn(minimumValue = 0f, maximumValue = bottom) },
            )
        val centre = draggedAt + (slot.center - slot.topLeft).toOffset()
        middleInWindow = coordinates?.localToWindow(centre) ?: centre
        order = landing(order = order, key = key, centre = centre, layout = layout)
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

    /** The grid now holds [items]: a card taken off that has gone from them may show again when it comes back. */
    fun holds(items: List<K>) {
        this.items = items
        if (taken !in items) taken = null
    }

    /**
     * The card was set down on the edit bar: it fades away where it was let go, the others staying where they made
     * room for it, and once it has, it is gone ([onGone]).
     */
    fun take(onGone: () -> Unit) {
        val key = dragged ?: return
        taken = key
        dropped = order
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
        dragged = null
    }

    // The card slides from where it was let go to its place, from the next layout on.
    private fun settle(key: K) {
        val from = draggedAt.round()
        val position = positions.getOrPut(key) { Animatable(from, IntOffset.VectorConverter) }
        targets.remove(key)
        scope.launch(start = CoroutineStart.UNDISPATCHED) { position.snapTo(from) }
    }
}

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
