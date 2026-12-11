package io.github.hazymorning.balm.ui.blocks

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue

/**
 * Dragging a row of a lazy list to a new place. The row follows the finger; whenever its middle crosses another
 * row the two swap in the data, and the offset is corrected so the row does not jump.
 */
class ReorderState(
    private val list: LazyListState,
    private val keys: () -> List<String>,
    private val onMove: (from: Int, to: Int) -> Unit,
) {
    var dragging by mutableStateOf<String?>(null)
        private set
    var offset by mutableFloatStateOf(0f)
        private set

    /** The list position the row had at the last swap; until the list lays it out elsewhere, no further swap. */
    private var waitingAt = -1

    fun start(key: String) {
        dragging = key
        offset = 0f
        waitingAt = -1
    }

    fun drag(delta: Float) {
        val key = dragging ?: return
        offset += delta
        val visible = list.layoutInfo.visibleItemsInfo
        val current = visible.firstOrNull { it.key == key } ?: return
        if (current.index == waitingAt) return
        val middle = current.offset + offset + current.size / 2f
        val order = keys()
        val target = visible.firstOrNull { item ->
            item.key != key && item.key in order && middle >= item.offset && middle <= item.offset + item.size
        } ?: return
        val from = order.indexOf(key)
        val to = order.indexOf(target.key as? String ?: return)
        if (from < 0 || to < 0) return
        onMove(from, to)
        waitingAt = current.index
        val landing = if (to > from) target.offset + target.size - current.size else target.offset
        offset += current.offset - landing
    }

    fun end() {
        dragging = null
        offset = 0f
    }
}

@Composable
fun rememberReorderState(list: LazyListState, keys: List<String>, onMove: (Int, Int) -> Unit): ReorderState {
    val currentKeys by rememberUpdatedState(keys)
    val move by rememberUpdatedState(onMove)
    return remember(list) { ReorderState(list, { currentKeys }, { from, to -> move(from, to) }) }
}
