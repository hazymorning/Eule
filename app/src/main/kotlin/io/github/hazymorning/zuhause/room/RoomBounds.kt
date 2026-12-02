package io.github.hazymorning.zuhause.room

import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.SharedTransitionScope.OverlayClip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.navigation3.ui.LocalNavAnimatedContentScope
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.haclient.RoomId

/** The scope a room grows in from its card; absent outside the app's screens, such as in a render. */
val LocalRoomTransition = staticCompositionLocalOf<SharedTransitionScope?> { null }

/**
 * The bounds a room shares between its card on Home and its own screen: opening, the card grows into the room on a
 * spring; closing, also under the back gesture, the room shrinks into its card. Its corners stay the card's while it
 * moves.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.roomBounds(room: RoomId): Modifier {
    val transition = LocalRoomTransition.current ?: return this
    val scope = LocalNavAnimatedContentScope.current
    return with(transition) {
        sharedBounds(
            sharedContentState = rememberSharedContentState(key = room),
            animatedVisibilityScope = scope,
            boundsTransform = { _, _ -> Motion.state() },
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(Radii.hero)),
        )
    }
}
