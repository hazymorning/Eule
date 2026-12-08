package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt

/**
 * How the button at the end of a room's bar ([RoomBar]), the one bar that stays over a page, keeps level with the
 * words beside it, where the room's name starts on the bar's line, as it does without a picture: while the page lies
 * at its top, the button stands in the middle of the head's words, the name over its line, however many lines they
 * take at whatever size of type; as the page scrolls, it goes up with them, until it stands in the middle of the bar's
 * own words, the bar's title over its line, where it stays, and where those come in once the head has gone under the
 * bar. So the button stands in the middle of the words beside it at rest, scrolled and on the way between, and moves
 * only as the words move. Every other page's head goes up with it as a whole, its button too ([LargeTitle]).
 *
 * The button and the head lie in two layers, the bar over the page and the first item of the list under it ([list]),
 * neither of which knows the other's size: the head and the bar tell the level where the middles of their words stand
 * as they are laid out ([headWords], [barWords]), and the bar reads those, and how far the list has scrolled, only as
 * it places its button, after the list has been laid out, so that the two never stand a frame apart.
 */
@Stable
public class HeadLevel internal constructor(private val list: LazyListState) {
    // Where the middle of the head's words stands under the top of the bar's row while the page lies at its top, in
    // pixels, as they were last laid out.
    internal var head: Int by mutableIntStateOf(0)

    // Where the middle of the bar's own words stands under the top of its row, in pixels, as they were last laid out: in
    // the middle of the bar's least height, lower where they grow taller at a large size of type.
    internal var bar: Int by mutableIntStateOf(0)

    // How far under the middle of the bar's words the button stands now: as far as the middle of the head's words still
    // does, none once they have gone up that far, or out of the list.
    internal fun drop(): Int {
        if (list.firstVisibleItemIndex != 0) return 0
        return (head - list.firstVisibleItemScrollOffset - bar).coerceAtLeast(0)
    }
}

/** The level the button of a bar keeps with the head of the page that [list] scrolls, the head its first item. */
@Composable
public fun rememberHeadLevel(list: LazyListState): HeadLevel = remember(list) { HeadLevel(list) }

/**
 * The words of a room's head, its name over its line: as far under the line that a bar's button stands on as every
 * head's title stands ([titleInset]), and telling [level], where the bar has a button, where their middle stands under
 * the bar's top as they are laid out, the head starting on the bar's line ([headInset]).
 */
@Composable
internal fun Modifier.headWords(level: HeadLevel?): Modifier {
    val inset = titleInset()
    val placed = padding(top = inset)
    if (level == null) return placed
    return placed.layout { measurable, constraints ->
        val words = measurable.measure(constraints)
        level.head = ((headInset + inset).toPx() + words.height / 2f).roundToInt()
        layout(words.width, words.height) { words.place(x = 0, y = 0) }
    }
}

/**
 * The words at the start of a bar, its title over its line, which the bar's button stands in the middle of: telling
 * [level], where the bar keeps one, where their middle stands under the bar's top as they are laid out.
 */
internal fun Modifier.barWords(level: HeadLevel?): Modifier =
    if (level == null) {
        this
    } else {
        layout { measurable, constraints ->
            val words = measurable.measure(constraints)
            level.bar = words.height / 2
            layout(words.width, words.height) { words.place(x = 0, y = 0) }
        }
    }

/** Places a bar's button as far under the middle of the bar's words as [level] says, where the bar keeps one. */
internal fun Modifier.levelWith(level: HeadLevel?): Modifier =
    if (level == null) this else offset { IntOffset(x = 0, y = level.drop()) }
