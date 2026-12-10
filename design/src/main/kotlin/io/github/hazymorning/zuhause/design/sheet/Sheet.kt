package io.github.hazymorning.zuhause.design.sheet

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

/**
 * A sheet: what a device, a player, the weather, the house's status or a step of edit mode opens, drawn in the app's
 * own window. It comes up from the screen's foot over a dimming scrim. On a phone ([isDockedIn]) it lies docked
 * there, across the whole screen, round at its top corners alone, its face running on under the bars at the screen's
 * foot and what it shows kept above them; on a wider screen it floats there, an item's gap ([Spacing.item]) off its
 * sides and over the bars at its foot or the keyboard, every corner round, `Sizes.sheetWidth` wide. Either way it is
 * as tall as what it shows and no taller, up to the room that leaves a section's gap under the status bar, beyond
 * which its content scrolls between its head and its foot. Every sheet has the one frame of
 * [SheetFrame] and keeps its rules: its [glyph], [title] and [subtitle] in its head, with a device's switch at the
 * head's end ([headEnd]), what it is for right under them, what it holds further folded away under a row that unfolds
 * it ([details]), and at its [foot] what it does, if anything. A pull up on it unfolds what it holds further, as a tap
 * on that row does.
 *
 * It follows a pull down (by its head, or past the top of its content), the scrim lightening as it goes, and leaves on
 * a tap on the scrim, the back gesture or a pull past the threshold, as the phone's own sheets do, or once [isOpen]
 * turns false, such as after its last step; it has no key that only closes it. TalkBack offers Close on it. A pull that
 * lets it go throws it on down the way the finger went ([SheetPull]). The back gesture plays its leaving as far as the
 * gesture has come; a gesture let go springs it back. [onDismiss] is called once, when it is gone. Place it last in a
 * box that fills the screen.
 */
@Composable
public fun Sheet(
    title: String,
    glyph: Glyph,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    isActive: Boolean = false,
    headEnd: (@Composable () -> Unit)? = null,
    foot: SheetFoot? = null,
    details: (@Composable ColumnScope.() -> Unit)? = null,
    isOpen: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = Zuhause.colours
    // How far the sheet is there, from 0, gone, to 1, open.
    val presence = remember { Animatable(0f) }
    var isLeaving by remember { mutableStateOf(false) }
    val leave = { isLeaving = true }
    val dismiss by rememberUpdatedState(onDismiss)
    LaunchedEffect(isOpen) { if (!isOpen) isLeaving = true }
    LaunchedEffect(isLeaving) {
        if (isLeaving) {
            presence.animateTo(targetValue = 0f, animationSpec = Motion.leave())
            dismiss()
        } else {
            presence.animateTo(targetValue = 1f, animationSpec = Motion.arrive())
        }
    }
    val back = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    // Let go, it settles back as a moved card settles into its place.
    val springBack = { scope.launch { back.animateTo(targetValue = 0f, animationSpec = Motion.move()) } }
    PredictiveBackHandler(enabled = !isLeaving) { progress ->
        progress
            .onCompletion { cancelled -> if (cancelled == null) leave() else springBack() }
            .collect { event -> back.snapTo(event.progress) }
    }
    var isUnfolded by rememberSaveable { mutableStateOf(false) }
    val hasDetails = details != null
    val pull = rememberSheetPull(onClose = leave, onLift = { if (hasDetails) isUnfolded = true })
    val close = stringResource(R.string.control_close)
    val density = LocalDensity.current
    val rise = with(density) { Sizes.sheetRise.toPx() }
    // What lies under a floating sheet: the bars at the screen's foot, or the keyboard; under a docked one, which runs
    // on under the bars, the keyboard alone.
    val below = WindowInsets.navigationBars.union(WindowInsets.ime).only(WindowInsetsSides.Bottom)
    val keyboard = WindowInsets.ime.only(WindowInsetsSides.Bottom)
    // What lies over it: the status bar, or a cutout in the screen.
    val over = WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)
    // How far the screens are dimmed: as far as the sheet is there, half as far once it is pulled to closing.
    val dim = remember(presence, back, pull) { { presence.value * (1f - back.value) * (1f - pull.share / 2) } }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val isDocked = isDockedIn(maxWidth)
        // How far under the sheet the screen's foot lies, which it comes up past and goes back down past.
        val under =
            if (isDocked) {
                keyboard.getBottom(density).toFloat()
            } else {
                below.getBottom(density) + with(density) { Spacing.item.toPx() }
            }
        // The gap a floating sheet keeps off the screen's sides and foot; a docked one keeps none.
        val gap = if (isDocked) 0.dp else Spacing.item
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = dim() }
                .background(colours.scrim)
                .pointerInput(Unit) { detectTapGestures { leave() } },
        )
        // Around the sheet nothing takes a touch of its own, so that a tap there reaches the scrim.
        Box(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .windowInsetsPadding(over)
                .windowInsetsPadding(if (isDocked) keyboard else below)
                .padding(start = gap, top = Spacing.section, end = gap, bottom = gap),
            contentAlignment = Alignment.BottomCenter,
        ) {
            Box(
                Modifier
                    .then(if (isDocked) Modifier else Modifier.widthIn(max = Sizes.sheetWidth))
                    .fillMaxWidth()
                    .graphicsLayer {
                        // It comes up from below the screen's foot, past the gap it floats over, and goes back down
                        // there; the back gesture sinks it and draws it in a little towards its foot.
                        val scale = 1f - back.value * SHRINK
                        translationY = pull.offset + (1f - presence.value) * (size.height + under) + back.value * rise
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(pivotFractionX = 0.5f, pivotFractionY = 1f)
                    }
                    .semantics {
                        paneTitle = title
                        dismiss(label = close) {
                            leave()
                            true
                        }
                    }
                    .testTag(TestTags.SHEET)
                    .nestedScroll(pull.connection)
                    .draggable(
                        state = pull.drag,
                        orientation = Orientation.Vertical,
                        enabled = !isLeaving,
                        onDragStopped = { velocity -> pull.release(velocity) },
                    ),
            ) {
                CompositionLocalProvider(LocalSheetDocked provides isDocked) {
                    SheetFrame(
                        title = title,
                        subtitle = subtitle,
                        glyph = glyph,
                        isActive = isActive,
                        headEnd = headEnd,
                        foot = foot,
                        details = details,
                        isUnfolded = isUnfolded,
                        onUnfold = { isUnfolded = it },
                        content = content,
                    )
                }
            }
        }
    }
}

// How much smaller a sheet draws as the back gesture takes it away.
private const val SHRINK = 0.04f
