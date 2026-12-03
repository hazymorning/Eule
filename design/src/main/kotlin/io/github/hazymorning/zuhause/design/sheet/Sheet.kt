package io.github.hazymorning.zuhause.design.sheet

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A bottom sheet over the whole screen, drawn in the app's own window: it slides up over a dimming scrim, follows a
 * drag down (also from the top of its scrolled content) and leaves on the close button, a tap on the scrim, Back or a
 * pull past the threshold, or once [isOpen] turns false, such as after its last step. The back gesture moves it down
 * and fades the scrim as far as the gesture has come; a gesture let go springs it back. [onDismiss] is called once,
 * when it is gone. Place it last in a box that fills the screen.
 */
@Composable
public fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    pin: Pin? = null,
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
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(visibleState = shown, enter = fadeIn(Motion.arrive()), exit = fadeOut(Motion.leave())) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = 1f - back.value }
                    .background(FixedColours.sheetScrim)
                    .pointerInput(Unit) { detectTapGestures { leave() } },
            )
        }
        AnimatedVisibility(
            visibleState = shown,
            modifier = Modifier.align(Alignment.BottomCenter),
            enter = Motion.riseIn,
            exit = Motion.sinkOut,
        ) {
            Box(
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(top = Spacing.xxl)
                    .offset { IntOffset(x = 0, y = pull.offset.roundToInt()) }
                    .graphicsLayer { translationY = back.value * size.height }
                    .fillMaxWidth()
                    .clip(SheetShape)
                    .background(colours.surfaceElevated)
                    .semantics { paneTitle = title }
                    .testTag(TestTags.SHEET)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .imePadding()
                    .nestedScroll(pull.connection),
            ) {
                SheetFrame(title = title, subtitle = subtitle, pin = pin, onClose = leave, content = content)
            }
        }
    }
}
