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
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.offset
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.SheetDepth
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.flow.onCompletion
import kotlinx.coroutines.launch

/**
 * A sheet: the dialog in the middle of the screen in which a device, a player, the weather, the house's status or a
 * step of edit mode opens, drawn in the app's own window. Every sheet has the one frame of [SheetFrame], and keeps its
 * rules: its [title] and [subtitle] in its head, what it is for right under them, and at its [foot] what belongs to no
 * one control, if anything. It is as wide as the screen allows inside its margins up to `Sizes.sheetWidth`, and as tall as what it
 * shows, up to the room that its margin leaves clear of the system bars and the keyboard ([sheetEnds]), beyond which
 * its content scrolls between its head and its foot. It stands in the middle of the screen, as far under its top as
 * over its foot. It fades in over a dimming scrim as it grows and rises a little into place, and the screens behind it
 * blur as far as it is there (behindSheets); in the light theme a soft shadow lifts it off them. It follows a pull down
 * (by its head, or past the top of its content), the screens coming forward again as it goes, and leaves on a tap on
 * the scrim, the back gesture or a pull past the threshold, as the phone's own sheets do, or once [isOpen] turns false,
 * such as after its last step; it has no key that only closes it. TalkBack offers Close on it. A pull that lets it go throws it on down the way the finger went while it fades ([SheetPull]). The
 * back gesture plays its leaving as far as the gesture has come; a gesture let go springs it back. [onDismiss] is
 * called once, when it is gone. Place it last in a box that fills the screen.
 */
@Composable
public fun Sheet(
    title: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    foot: SheetFoot? = null,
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
    val pull = rememberSheetPull(onClose = leave)
    val close = stringResource(R.string.control_close)
    val rise = with(LocalDensity.current) { Sizes.sheetRise.toPx() }
    // How far the screens are set back, dimmed and blurred: as far as the sheet is there, half as far once it is pulled
    // to closing.
    val setBack = remember(presence, back, pull) { { presence.value * (1f - back.value) * (1f - pull.share / 2) } }
    SheetDepth(setBack)
    Box(modifier.fillMaxSize()) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = setBack() }
                .background(colours.scrim)
                .pointerInput(Unit) { detectTapGestures { leave() } },
        )
        // The margins around the sheet take no touch of their own, so that a tap on them reaches the scrim.
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.Center,
        ) {
            val side = sheetSide(maxWidth)
            Box(
                Modifier
                    .padding(horizontal = side)
                    .clearOfBars(margin = side)
                    .widthIn(max = Sizes.sheetWidth)
                    .fillMaxWidth()
                    .graphicsLayer {
                        val shown = presence.value
                        val scale = 1f - (1f - shown + back.value) * SHRINK
                        alpha = shown * (1f - back.value / 2)
                        translationY = pull.offset + (1f - shown + back.value) * rise
                        scaleX = scale
                        scaleY = scale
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
                SheetFrame(title = title, subtitle = subtitle, foot = foot, content = content)
            }
        }
    }
}

// Keeps a sheet its [margin] clear of the bars above and below it and of the keyboard, at the ends [sheetEnds] gives.
@Composable
private fun Modifier.clearOfBars(margin: Dp): Modifier {
    val bars = WindowInsets.systemBars.union(WindowInsets.displayCutout)
    val keyboard = WindowInsets.ime
    return layout { measurable, constraints ->
        val (above, below) =
            sheetEnds(
                top = bars.getTop(this),
                bottom = bars.getBottom(this),
                keyboard = keyboard.getBottom(this),
                margin = margin.roundToPx(),
            )
        val placeable = measurable.measure(constraints.offset(vertical = -(above + below)))
        layout(placeable.width, constraints.constrainHeight(above + placeable.height + below)) {
            placeable.place(x = 0, y = above)
        }
    }
}

/**
 * How far a sheet keeps from the screen's top and from its foot, in pixels: its [margin] past the taller of the bars
 * at the [top] and the [bottom], at both ends alike, so that it stands in the middle of the screen and a long sheet
 * ends as far over the foot as it begins under the top, never reaching from bar to bar. The [keyboard], as it comes up,
 * lifts the foot to the margin over it, and the top gives up as much, down to the margin under its bar, so that the
 * sheet rises with the keyboard before it grows shorter.
 */
internal fun sheetEnds(top: Int, bottom: Int, keyboard: Int, margin: Int): Pair<Int, Int> {
    val ends = maxOf(top, bottom) + margin
    val below = maxOf(ends, keyboard + margin)
    val above = maxOf(top + margin, ends - (below - ends))
    return above to below
}

/**
 * The margin between a sheet and the sides of a screen [width] wide: [Spacing.sheetSide], as far as the sheet keeps the
 * room its content is laid out for, [Sizes.sheetRoom] grown with the text; on a narrower screen or with larger text it
 * gives that margin up, down to the page's ([Spacing.page]).
 */
@Composable
@ReadOnlyComposable
public fun sheetSide(width: Dp): Dp {
    val room = Sizes.sheetRoom * LocalDensity.current.fontScale
    return ((width - room) / 2).coerceIn(Spacing.page, Spacing.sheetSide)
}

// How much smaller a sheet is as it begins to come in, or is about to be gone.
private const val SHRINK = 0.04f
