package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.rememberSplineBasedDecay
import androidx.compose.foundation.gestures.snapping.SnapLayoutInfoProvider
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.snapFlingBehavior
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing

/**
 * Home's row of room cards (components 4.3): it slides sideways and snaps each card's start to the
 * margin, the last card's end to the other margin, and shows `Spacing.roomCardPeek` of the next
 * card. Each [card] is drawn as wide as a room card for the window; one room leaves the peek empty.
 * The row is lazy and takes only sideways drags. With [move], a card picked up in edit mode moves
 * along the row, which turns by one card at its edges.
 */
@Composable
public fun <T> RoomRow(
    rooms: List<T>,
    key: (T) -> Any,
    modifier: Modifier = Modifier,
    state: LazyListState = rememberLazyListState(),
    move: MoveState? = null,
    isEditing: Boolean = false,
    card: @Composable (T) -> Unit,
) {
    val decay = rememberSplineBasedDecay<Float>()
    val fling =
        remember(state, decay) {
            snapFlingBehavior(
                snapLayoutInfoProvider = SnapLayoutInfoProvider(state, SnapPosition.Start),
                decayAnimationSpec = decay,
                snapAnimationSpec = Motion.roomRowSnap(),
            )
        }
    BoxWithConstraints(modifier.fillMaxWidth()) {
        val width = roomCardWidth(window = maxWidth)
        LazyRow(
            state = state,
            contentPadding = PaddingValues(horizontal = Spacing.screenMargin),
            horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap),
            flingBehavior = fling,
            modifier = if (move == null) Modifier else Modifier.move(move, isEditing),
        ) {
            items(move?.shown(rooms, key) ?: rooms, key = key) { room ->
                val moving =
                    if (move == null) {
                        Modifier
                    } else {
                        Modifier.moving(state = move, key = key(room), radius = Radii.roomCard, scope = this)
                    }
                Box(moving.width(width)) { card(room) }
            }
        }
    }
}

/** W − margin − gap − peek, never below `Sizes.roomCardMinWidth` (components 4.1). */
internal fun roomCardWidth(window: Dp): Dp =
    maxOf(
        a = window - Spacing.screenMargin - Spacing.cardGap - Spacing.roomCardPeek,
        b = Sizes.roomCardMinWidth,
    )
