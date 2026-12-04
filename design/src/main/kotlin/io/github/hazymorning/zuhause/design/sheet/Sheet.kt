package io.github.hazymorning.zuhause.design.sheet

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face
import kotlin.math.roundToInt
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

/**
 * A sheet: the dialog in the middle of the screen in which a device, a player, the weather, the house's status or a
 * step of edit mode opens, drawn in the app's own window. Every sheet has the one frame of [SheetFrame], as wide as the
 * screen allows inside its margins up to `Sizes.sheetWidth`, and as tall as what it shows up to the screen's height,
 * beyond which its content scrolls under its head. It fades in over a dimming scrim as it rises a little into place,
 * keeps clear of the system bars and the keyboard, follows a pull down (by its head, or past the top of its content)
 * and leaves on the close button, a tap on the scrim, Back or a pull past the threshold, or once [isOpen] turns false,
 * such as after its last step. The back gesture plays its leaving as far as the gesture has come; a gesture let go
 * springs it back. [onDismiss] is called once, when it is gone. Place it last in a box that fills the screen.
 */
@Composable
public fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isOpen: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = Zuhause.colours
    val shown = remember { MutableTransitionState(false) }
    var isLeaving by remember { mutableStateOf(false) }
    val leave = {
        isLeaving = true
        shown.targetState = false
    }
    LaunchedEffect(isOpen) { if (isOpen) shown.targetState = true else leave() }
    val dismiss by rememberUpdatedState(onDismiss)
    val isGone = isLeaving && shown.isIdle && !shown.currentState
    LaunchedEffect(isGone) { if (isGone) dismiss() }
    val back = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // Let go, it settles back as a moved card settles into its place.
    val springBack = { scope.launch { back.animateTo(targetValue = 0f, animationSpec = Motion.reorder()) } }
    PredictiveBackHandler(enabled = !isLeaving) { progress ->
        progress
            .onCompletion { cancelled -> if (cancelled == null) leave() else springBack() }
            .collect { event -> back.snapTo(event.progress) }
    }
    val pull = rememberSheetPull(onClose = leave)
    val rise = with(LocalDensity.current) { Sizes.sheetRise.roundToPx() }
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = shown, enter = fadeIn(Motion.arrive()), exit = fadeOut(Motion.leave())) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = (1f - back.value) * (1f - pull.share / 2) }
                    .background(colours.scrim)
                    .pointerInput(Unit) { detectTapGestures { leave() } },
            )
        }
        // The margins around the sheet take no touch of their own, so that a tap on them reaches the scrim.
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(vertical = Spacing.l),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedVisibility(
                visibleState = shown,
                modifier = Modifier.padding(horizontal = sheetSide(maxWidth)),
                enter = fadeIn(Motion.arrive()) + slideInVertically(Motion.arrive()) { rise },
                exit = fadeOut(Motion.leave()) + slideOutVertically(Motion.leave()) { rise },
            ) {
                Box(
                    Modifier
                        .widthIn(max = Sizes.sheetWidth)
                        .fillMaxWidth()
                        .offset { IntOffset(x = 0, y = pull.offset.roundToInt()) }
                        .graphicsLayer {
                            translationY = back.value * rise
                            alpha = 1f - back.value / 2
                        }
                        .clip(SheetShape)
                        .face(colours.nav, SheetShape)
                        .semantics { paneTitle = title }
                        .testTag(TestTags.SHEET)
                        .nestedScroll(pull.connection)
                        .draggable(
                            state = pull.drag,
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity -> pull.release(velocity) },
                        ),
                ) {
                    OnSurface { SheetFrame(title = title, subtitle = subtitle, onClose = leave, content = content) }
                }
            }
        }
    }
}

/**
 * The margin between a sheet and the sides of a screen [width] wide: [Spacing.sheetSide], as far as the sheet keeps the
 * room its content is laid out for, [Sizes.sheetRoom] grown with the text; on a narrower screen or with larger text it
 * gives that margin up, down to [Spacing.l].
 */
@Composable
@ReadOnlyComposable
public fun sheetSide(width: Dp): Dp {
    val room = Sizes.sheetRoom * LocalDensity.current.fontScale
    return ((width - room) / 2).coerceIn(Spacing.l, Spacing.sheetSide)
}
