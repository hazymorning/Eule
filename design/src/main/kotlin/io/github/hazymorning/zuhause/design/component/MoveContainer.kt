package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import io.github.hazymorning.zuhause.design.Motion

/** What a move needs of the lazy container it moves items in: scrolling, and a row's turn. */
internal interface MoveContainer {
    val isVertical: Boolean

    suspend fun scrollBy(px: Float)

    /** Turns a row by one item, forward or back, with `Motion.roomRowSnap`. */
    suspend fun turn(forward: Boolean)

    /**
     * Keeps the scroll position by index before the shown order changes, so that the list does not
     * follow its first visible item when that item is the one picked up.
     */
    fun keepPosition()
}

/** A vertical grid: it scrolls and never turns. */
internal fun gridMoveContainer(grid: LazyGridState): MoveContainer =
    object : MoveContainer {
        override val isVertical: Boolean = true

        override suspend fun scrollBy(px: Float) {
            grid.scrollBy(px)
        }

        override suspend fun turn(forward: Boolean) = Unit

        override fun keepPosition() {
            grid.requestScrollToItem(
                index = grid.firstVisibleItemIndex,
                scrollOffset = grid.firstVisibleItemScrollOffset,
            )
        }
    }

/** A list: a vertical one scrolls, a row turns by one item. */
internal fun listMoveContainer(list: LazyListState): MoveContainer =
    object : MoveContainer {
        override val isVertical: Boolean
            get() = list.layoutInfo.orientation == Orientation.Vertical

        override suspend fun scrollBy(px: Float) {
            list.scrollBy(px)
        }

        override suspend fun turn(forward: Boolean) {
            val info = list.layoutInfo
            val first = info.visibleItemsInfo.firstOrNull() ?: return
            val step = (first.size + info.mainAxisItemSpacing).toFloat()
            list.animateScrollBy(value = if (forward) step else -step, animationSpec = Motion.roomRowSnap())
        }

        override fun keepPosition() {
            list.requestScrollToItem(
                index = list.firstVisibleItemIndex,
                scrollOffset = list.firstVisibleItemScrollOffset,
            )
        }
    }
