package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.component.MoveState

/** Once the container is laid out, shows the item of [key] picked up at [slot], moved by [by]. */
@Composable
internal fun MoveStill(move: MoveState, key: Any, slot: Int, by: DpOffset) {
    val offset = with(LocalDensity.current) { Offset(x = by.x.toPx(), y = by.y.toPx()) }
    LaunchedEffect(move) {
        withFrameNanos { }
        move.still(key = key, slot = slot, by = offset)
    }
}

// The finger's offset from the pick-up point in the move stills.
internal val MOVE_STILL_X = 120.dp
internal val MOVE_STILL_Y = 24.dp
