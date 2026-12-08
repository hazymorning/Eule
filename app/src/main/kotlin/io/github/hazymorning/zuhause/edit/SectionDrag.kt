package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.LocalPinnableContainer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.offset
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.PageSection
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.edit.AutoScroll
import io.github.hazymorning.zuhause.design.edit.DragScroll
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.lifted
import io.github.hazymorning.zuhause.design.theme.roundOf
import io.github.hazymorning.zuhause.design.theme.rounded
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * The sections of one page as edit mode arranges them by their headings, in a list ([scroll]) that holds each section
 * as an item of its own, its heading over what it holds ([PageSection]). A touch on a heading's grip picks its section
 * up at once, a long press anywhere on the heading too; then every section folds to its heading ([fold]) around the one
 * held, which stays where it was, so that the page is a short list of names to put in order. The held heading follows
 * the finger; once the sections have folded, the others make room as its middle passes theirs, sliding to their
 * places ([isReordering]), and the list scrolls under it at its edges. Where the
 * finger lets go the section is moved for good ([onMove], by its key and the keys of the sections it now lies between)
 * and the sections unfold around it, where it was let go, or as near as the list shows. A tap on a heading opens what
 * changes its section.
 */
@Stable
internal class SectionDrag<K : Any>(private val scope: CoroutineScope, internal val scroll: DragScroll) {
    private val list = scroll.list

    /** The section held, null while none is. */
    var held: K? by mutableStateOf(null)
        private set

    /** How far the sections are folded to their headings, from none (0) to all the way (1). */
    val fold: Float get() = folding.value

    /**
     * Whether the sections make room for the one held, sliding to their places as it passes them: from when they have
     * folded to their headings until it is let go. As they fold and unfold, each lies where the ones above it are laid
     * out, frame by frame, as they shrink and grow.
     */
    val isReordering: Boolean get() = held != null && isFolded

    /** Moves a section for good, by its key, before the one and after the other it now lies between. */
    var onMove: (key: K, before: K?, after: K?) -> Unit = { _, _, _ -> }

    /** The key of a section among the list's items, and its index there in the order shown. */
    var itemKey: (K) -> Any = { it }
    var indexOf: (K) -> Int = { 0 }

    /** Where the finger holding a section is in the window. */
    var finger: Float by mutableFloatStateOf(0f)
        private set

    private var items: List<K> = emptyList()
    private var order: List<K> by mutableStateOf(emptyList())
    private var dropped: List<K>? by mutableStateOf(null)
    private var droppedFrom: List<K> = emptyList()
    private var origin: List<K> = emptyList()
    private val folding = Animatable(0f)
    private var isFolded by mutableStateOf(false)
    private val settle = Animatable(1f)
    private var settling: K? by mutableStateOf(null)
    private var grab = 0f

    // How tall the held section is drawn: all of it as it is picked up, its heading alone once it has folded.
    private var height = 0
    private var dropTop = 0f

    // Where the list's content starts in the window, so that the items' offsets can be told in the window.
    private var start = 0f

    /**
     * The sections in the order to show for [items]: as the held one would land, or as it was set down until that
     * applies.
     */
    fun shown(items: List<K>): List<K> {
        this.items = items
        val set = dropped
        return when {
            held != null -> order
            set != null && items == droppedFrom -> set
            else -> items
        }
    }

    /** The sections in the order shown, as the page last gave them ([shown]). */
    val sections: List<K> get() = shown(items)

    /** Whether [key]'s heading is drawn over the others: held, or settling after it was let go. */
    fun isLifted(key: K): Boolean = key == held || key == settling

    /**
     * How far [key]'s heading is drawn from its place at [slot] in the window: under the finger, or on its way back.
     */
    fun offsetOf(key: K, slot: Float): Float =
        when (key) {
            held -> finger - grab - slot
            settling -> (dropTop - slot) * (1f - settle.value)
            else -> 0f
        }

    /**
     * Picks [key] up under a finger at [y] in the window, its heading drawn at [drawn] and in its place at [slot]. The
     * sections fold to their headings, the held one staying where it is.
     */
    fun pickUp(key: K, y: Float, drawn: Float, slot: Float) {
        val info = infoOf(key)
        if (held != null || info == null) return
        start = slot - info.offset
        origin = shown(items)
        order = origin
        dropped = null
        grab = y - drawn
        height = info.size
        finger = y
        settling = null
        isFolded = false
        held = key
        val kept = info.offset
        scope.launch {
            folding.animateTo(1f, Motion.move()) { list.requestScrollToItem(indexOf(key), -kept) }
            isFolded = true
            // The held heading passes what the finger has already reached.
            follow()
        }
    }

    /**
     * The finger is at [y] in the window: the heading follows, and once the sections have folded it passes a neighbour
     * whose middle it crosses.
     */
    fun dragTo(y: Float) {
        val key = held ?: return
        finger = y
        infoOf(key)?.let { height = it.size }
        if (!isFolded) return
        val middle = y - grab + height / 2f
        val at = order.indexOf(key)
        val next = order.getOrNull(at + 1)?.let(::middleOf)
        val previous = order.getOrNull(at - 1)?.let(::middleOf)
        when {
            next != null && middle > next -> order = order.swapped(at, at + 1)
            previous != null && middle < previous -> order = order.swapped(at, at - 1)
        }
    }

    /** The list scrolled under a still finger: the held heading passes what came under it. */
    fun follow() {
        dragTo(finger)
    }

    /** The finger let go: the section is moved where it lies, if anywhere new, and the sections unfold around it. */
    fun drop() {
        val key = held ?: return
        val at = order.indexOf(key)
        val isMoved = order != origin
        dropTop = finger - grab
        dropped = order
        droppedFrom = items
        settling = key
        held = null
        isFolded = false
        if (isMoved) onMove(key, order.getOrNull(at + 1), order.getOrNull(at - 1))
        // Its place stays where it was let go, or as near as is in sight, under what floats over the list or above it.
        val shown = dropTop.coerceAtMost(scroll.shownBottom - height).coerceAtLeast(scroll.shownTop)
        val kept = (start - shown).roundToInt()
        scope.launch {
            settle.snapTo(0f)
            launch {
                settle.animateTo(1f, Motion.move())
                if (settling == key) settling = null
            }
            folding.animateTo(0f, Motion.move()) { list.requestScrollToItem(indexOf(key), kept) }
        }
    }

    private fun infoOf(key: K): LazyListItemInfo? {
        val item = itemKey(key)
        return list.layoutInfo.visibleItemsInfo.find { it.key == item }
    }

    // The middle of [key]'s heading in the window, where it is laid out; null while it is out of sight.
    private fun middleOf(key: K): Float? = infoOf(key)?.let { start + it.offset + it.size / 2f }
}

@Composable
internal fun <K : Any> rememberSectionDrag(scroll: DragScroll): SectionDrag<K> {
    val scope = rememberCoroutineScope()
    return remember(scroll) { SectionDrag(scope, scroll) }
}

/** While a section is held ([drag]), the list it lies in scrolls under it at its top and its bottom. */
@Composable
internal fun <K : Any> HeldSectionScroll(drag: SectionDrag<K>) {
    if (drag.held == null) return
    val scroll = drag.scroll
    AutoScroll(
        scroll = scroll,
        pointer = { Offset(0f, drag.finger) },
        speed = { edge, fastest -> scroll.speedAt(y = drag.finger, edge = edge, fastest = fastest) },
        scrollBy = { scroll.list.scrollBy(it) },
        onScrolled = drag::follow,
    )
}

/**
 * Whether a page's sections are coming to new places at a stroke: for a moment ([Motion.arranging]) after [keys], the
 * sections it shows, have changed which they are, or edit mode has come or gone ([isEditing]), which gives headings to
 * sections without one, shows the empty ones and shows grids whole. Meanwhile the sections slide to their places
 * ([PageSection]) and what changes size in them takes its new size at once
 * ([LocalArranging]), so that the one slide moves it all, and what comes fades in once it has room.
 */
@Composable
internal fun rememberArranging(keys: List<Any>, isEditing: Boolean): Boolean {
    val now = keys.toSet() to isEditing
    var settled by remember { mutableStateOf(now) }
    LaunchedEffect(now) {
        delay(Motion.arranging)
        settled = now
    }
    return now != settled
}

/** Whether the page's sections are coming to new places at a stroke ([rememberArranging]). */
internal val LocalArranging: ProvidableCompositionLocal<Boolean> = compositionLocalOf { false }

/**
 * What a section holds as edit mode arranges the sections ([drag]): it folds away to nothing under its heading while a
 * section is held, fading as it goes, and comes back as the held one is let go. It fades whole, inside the edge it
 * folds behind, so that nothing of it is drawn past that edge.
 */
internal fun <K : Any> Modifier.foldedBy(drag: SectionDrag<K>): Modifier =
    graphicsLayer { clip = drag.fold > 0f }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, (placeable.height * (1f - drag.fold)).roundToInt()) { placeable.place(0, 0) }
        }.graphicsLayer {
            alpha = (1f - drag.fold * 2f).coerceIn(0f, 1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
        }

/**
 * A section's heading as edit mode arranges it ([drag]): while the sections are folded it stands on a face of its own,
 * a little larger than its line, so that the folded page reads as a list of sections to move; the held one is lifted
 * and follows the finger over the others. In edit mode ([isEditing]) a tap opens what changes the section ([onTap]); a
 * touch on its grip, at the end of the line, picks it up at once, and a long press anywhere on it too. TalkBack moves
 * the section a place earlier or later instead.
 */
@Composable
internal fun <K : Any> Modifier.arrangedHeading(
    drag: SectionDrag<K>,
    key: K,
    isEditing: Boolean,
    onTap: () -> Unit,
): Modifier {
    if (!isEditing) return this
    val haptics = LocalHapticFeedback.current
    val tap by rememberUpdatedState(onTap)
    val face = Zuhause.colours.surfaceOff
    val isLifted = drag.isLifted(key)
    val radius = Radii.control
    val shadow = Modifier.lifted(isLifted = isLifted, shape = rounded(radius))
    val change = stringResource(R.string.edit_change_action)
    val moves = moveLabels()
    // Where the heading has its place, and where it is drawn.
    val places = remember { arrayOfNulls<LayoutCoordinates>(2) }
    // The held heading stays with the finger, also where the list scrolls its place out of sight.
    val pinnable = LocalPinnableContainer.current
    val isHeld = drag.held == key
    DisposableEffect(isHeld, pinnable) {
        val pin = if (isHeld) pinnable?.pin() else null
        onDispose { pin?.release() }
    }
    return zIndex(if (isLifted) 1f else 0f)
        .onGloballyPositioned { places[0] = it }
        .layout { measurable, constraints ->
            val placeable = measurable.measure(constraints)
            layout(placeable.width, placeable.height) {
                val slot = coordinates?.positionInWindow()?.y
                placeable.place(0, if (slot == null) 0 else drag.offsetOf(key, slot).roundToInt())
            }
        }.outset(horizontal = Spacing.item, vertical = Spacing.related) {
            then(shadow).drawBehind {
                drawRoundRect(
                    color = face.copy(alpha = face.alpha * drag.fold),
                    cornerRadius = CornerRadius(roundOf(radius.toPx(), size.minDimension)),
                )
            }
        }.onGloballyPositioned { places[1] = it }
        .semantics {
            onClick(label = change) {
                tap()
                true
            }
            customActions = moveActions(key = key, shown = drag.sections, onMove = drag.onMove, labels = moves)
        }.pointerInput(drag, key) {
            val zone = Sizes.gripZone.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                val isGrip = down.position.x >= size.width - zone
                when (if (isGrip) awaitGrip(down) else awaitPress(down)) {
                    Press.Tap -> tap()
                    Press.Moved -> Unit
                    Press.Long -> {
                        val drawn = places[1]
                        val windowY = { at: Offset -> drawn?.localToWindow(at)?.y ?: at.y }
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        drag.pickUp(
                            key = key,
                            y = windowY(down.position),
                            drawn = windowY(Offset.Zero),
                            slot = places[0]?.positionInWindow()?.y ?: windowY(Offset.Zero),
                        )
                        try {
                            var isHeldDown = true
                            while (isHeldDown) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                event.changes.forEach { it.consume() }
                                val moved = event.changes.find { it.id == down.id }
                                if (moved == null || !moved.pressed) {
                                    isHeldDown = false
                                } else {
                                    drag.dragTo(windowY(moved.position))
                                }
                            }
                        } finally {
                            drag.drop()
                        }
                    }
                }
            }
        }
}

// What [decorated] draws around a line, drawn [horizontal] and [vertical] past its edges, the line itself standing
// where it would without: the face of a folded heading and its shadow.
private fun Modifier.outset(horizontal: Dp, vertical: Dp, decorated: Modifier.() -> Modifier): Modifier =
    layout { measurable, constraints ->
        val x = horizontal.roundToPx()
        val y = vertical.roundToPx()
        val placeable = measurable.measure(constraints.offset(horizontal = 2 * x, vertical = 2 * y))
        layout(placeable.width - 2 * x, placeable.height - 2 * y) { placeable.place(-x, -y) }
    }.decorated()
        .layout { measurable, constraints ->
            val x = horizontal.roundToPx()
            val y = vertical.roundToPx()
            val placeable = measurable.measure(constraints.offset(horizontal = -2 * x, vertical = -2 * y))
            layout(placeable.width + 2 * x, placeable.height + 2 * y) { placeable.place(x, y) }
        }

private fun <K> List<K>.swapped(from: Int, to: Int): List<K> = toMutableList().apply { add(to, removeAt(from)) }
