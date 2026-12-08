package io.github.hazymorning.zuhause.design.remote

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.AwaitPointerEventScope
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A rocker as a remote has one for the volume or the channel, on the quiet face of the remote's keys and with their
 * corners, two keys tall on the remote's grid: its upper half goes up and its lower half down, and between them stand
 * its [label] ("CH"), where its signs alone do not tell what it sets, and its [value] ("18 %"), which a screen reader
 * says as [name] ("Volume") and the value. Each half is a key as wide as the rocker; a finger that holds it repeats it,
 * as [onUp] and [onDown] are told.
 */
@Composable
public fun Rocker(
    name: String,
    upGlyph: Glyph,
    downGlyph: Glyph,
    upDescription: String,
    downDescription: String,
    onUp: (isRepeat: Boolean) -> Unit,
    onDown: (isRepeat: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    value: String? = null,
) {
    val colours = Zuhause.colours
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.rocker)
            .background(Zuhause.controlFace, RoundedCornerShape(Radii.control)),
    ) {
        Column(modifier = Modifier.matchParentSize()) {
            RockerKey(upGlyph, upDescription, onUp, Alignment.TopCenter, Modifier.weight(1f))
            RockerKey(downGlyph, downDescription, onDown, Alignment.BottomCenter, Modifier.weight(1f))
        }
        // The words set the rocker's height: the keys' signs stand above and below them, whatever the font's size.
        Column(
            modifier =
            Modifier
                .align(Alignment.Center)
                .padding(vertical = SIGN_ROOM)
                .clearAndSetSemantics {
                    contentDescription = listOfNotNull(name, value).joinToString(" ")
                    liveRegion = LiveRegionMode.Polite
                },
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (label != null) {
                Text(text = label, style = Zuhause.type.label, colour = colours.textTertiary, maxLines = 1)
            }
            if (value != null) {
                Text(text = value, style = Zuhause.type.label, colour = colours.textPrimary, maxLines = 1)
            }
        }
    }
}

// One half of a rocker, all of it the key: its sign at its outer end.
@Composable
private fun RockerKey(
    glyph: Glyph,
    description: String,
    onPress: (isRepeat: Boolean) -> Unit,
    alignment: Alignment,
    modifier: Modifier,
) {
    var isPressed by remember { mutableStateOf(false) }
    val shown by animateFloatAsState(if (isPressed) Motion.pressDim else 1f, Motion.dim(), label = "press")
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .repeatingKey(description = description, onPress = onPress, onPressed = { isPressed = it }),
        contentAlignment = alignment,
    ) {
        Box(
            modifier = Modifier.padding(vertical = Spacing.line).height(Sizes.button).graphicsLayer { alpha = shown },
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(glyph = glyph, tint = Zuhause.colours.textPrimary, size = Sizes.iconSmall)
        }
    }
}

/**
 * A key that a tap presses once and a finger that holds it presses again and again: after [Timing.remoteHold], then
 * every [Timing.remoteRepeat], until it lifts, slides off or scrolls the list. [onPress] is told whether a press
 * repeats; a press is felt as a key, a repeat as a light tick. [onPressed] tells whether a finger holds it down. Its
 * touches are held, so that holding it is never taken for a long press on what lies around it.
 */
@Composable
private fun Modifier.repeatingKey(
    description: String,
    onPress: (isRepeat: Boolean) -> Unit,
    onPressed: (Boolean) -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val pressing by rememberUpdatedState(onPress)
    val pressed by rememberUpdatedState(onPressed)
    val send = { isRepeat: Boolean ->
        haptics.performHapticFeedback(
            if (isRepeat) HapticFeedbackType.SegmentFrequentTick else HapticFeedbackType.VirtualKey,
        )
        pressing(isRepeat)
    }
    return semantics {
        contentDescription = description
        role = Role.Button
        onClick {
            send(false)
            true
        }
    }
        .heldTouch()
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown()
                pressed(true)
                var count = 0
                try {
                    val lift =
                        holding {
                            send(count > 0)
                            count++
                        }.lift
                    if (lift != null && count == 0) {
                        lift.consume()
                        send(false)
                    }
                } finally {
                    pressed(false)
                }
            }
        }
}

// Waits while a finger holds a key, [onRepeat] after the hold and then at each repeat; how the touch ended.
private suspend fun AwaitPointerEventScope.holding(onRepeat: () -> Unit): End {
    var wait = Timing.remoteHold.inWholeMilliseconds
    while (true) {
        withTimeoutOrNull(wait) { End(waitForUpOrCancellation()) }?.let { return it }
        onRepeat()
        wait = Timing.remoteRepeat.inWholeMilliseconds
    }
}

// How a touch on a key ended: lifted on it, or, without [lift], taken by a scroll or slid off it.
private class End(val lift: PointerInputChange?)

// Above and below a rocker's words, the room for its keys' signs.
private val SIGN_ROOM = Spacing.line + Sizes.button

/**
 * A key of the remote on its grid, such as mute and play, Back and Home between its rockers: the quiet face of the
 * remote's keys, as large as its cell, with its [glyph] in the middle. While what it stands for is on ([isOn]), such
 * as mute while the sound is off or pause while the TV plays, it is raised as a tile that is on.
 */
@Composable
public fun RemoteKeyButton(
    glyph: Glyph,
    description: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    isOn: Boolean = false,
) {
    val colours = Zuhause.colours
    val haptics = LocalHapticFeedback.current
    val raise by animateFloatAsState(if (isOn) 1f else 0f, Motion.state(), label = "raise")
    val face by animateColorAsState(
        if (isOn) colours.surfaceOn else Zuhause.controlFace,
        Motion.state(),
        label = "face",
    )
    Box(
        modifier =
        modifier
            .tappable(
                onTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onPress()
                },
            )
            .semantics { contentDescription = description }
            .raisedBy(raise = raise, face = face, shape = RoundedCornerShape(Radii.control)),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = colours.textPrimary)
        }
    }
}
