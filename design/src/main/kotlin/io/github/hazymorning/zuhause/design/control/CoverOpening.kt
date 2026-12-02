package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.weatherGradient

/**
 * A window and its blind under [label] and [valueText]: the sky shows through the open [fraction]
 * (0 closed, 1 open), the slats above it. With [onChange] a drag up or down moves the blind, ticking
 * at either end, and [onChangeFinished] follows when the finger lifts; without it the window only shows.
 */
@Composable
public fun CoverOpening(
    label: String,
    valueText: String,
    fraction: Float,
    modifier: Modifier = Modifier,
    onChange: ((Float) -> Unit)? = null,
    onChangeFinished: () -> Unit = {},
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    var isDragging by remember { mutableStateOf(false) }
    val animated = remember { Animatable(fraction) }
    // The blind follows the finger at once and moves to any other value.
    LaunchedEffect(fraction, isDragging) {
        if (isDragging) animated.snapTo(fraction) else animated.animateTo(fraction, Motion.state())
    }
    val shape = RoundedCornerShape(Radii.block)
    val drag =
        if (onChange == null) {
            Modifier
        } else {
            Modifier.blindDrag(
                fraction = fraction,
                onDragging = { isDragging = it },
                onChange = onChange,
                onChangeFinished = onChangeFinished,
            )
        }
    val meaning =
        Modifier.semantics {
            contentDescription = label
            progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
            if (onChange != null) {
                setProgress { value ->
                    onChange(value)
                    onChangeFinished()
                    true
                }
            }
        }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.label)) {
        Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(Spacing.inline)) {
            Text(text = label, style = type.label, colour = colours.inkMuted, modifier = Modifier.weight(1f))
            Text(text = valueText, style = type.value, colour = colours.ink)
        }
        Box(
            modifier =
            Modifier
                .fillMaxWidth()
                .height(Sizes.coverOpening)
                .then(meaning)
                .then(drag)
                .clip(shape)
                .background(weatherGradient(colours))
                .border(Sizes.hairline, colours.rim, shape)
                .drawBehind { drawBlind(colours, open = if (isDragging) fraction else animated.value) },
        )
    }
}

// A drag up or down sets the opening under the finger, ticking at either end; the finger lifting finishes it.
@Composable
private fun Modifier.blindDrag(
    fraction: Float,
    onDragging: (Boolean) -> Unit,
    onChange: (Float) -> Unit,
    onChangeFinished: () -> Unit,
): Modifier {
    val haptics = LocalHapticFeedback.current
    val current by rememberUpdatedState(fraction)
    val change by rememberUpdatedState(onChange)
    val finished by rememberUpdatedState(onChangeFinished)
    return pointerInput(Unit) {
        val at = { y: Float -> (1f - y / size.height).coerceIn(minimumValue = 0f, maximumValue = 1f) }
        val end = {
            onDragging(false)
            finished()
        }
        detectVerticalDragGestures(
            onDragStart = { onDragging(true) },
            onDragEnd = end,
            onDragCancel = end,
            onVerticalDrag = { pointer, _ ->
                val next = at(pointer.position.y)
                val isEnd = next == 0f || next == 1f
                if (isEnd && next != current) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                change(next)
            },
        )
    }
}

// The window's four panes, then the blind down to the open part: slats a hairline apart and its rail at the foot.
private fun DrawScope.drawBlind(colours: Colours, open: Float) {
    val line = Sizes.hairline.toPx()
    val bar = { colour: Color, top: Float, height: Float ->
        drawRect(colour, topLeft = Offset(x = 0f, y = top), size = Size(width = size.width, height = height))
    }
    drawRect(colours.rim, topLeft = Offset(x = size.width / 2, y = 0f), size = Size(width = line, height = size.height))
    bar(colours.rim, size.height / 2, line)
    val blind = size.height * (1f - open)
    bar(colours.surfaceMuted, 0f, blind)
    val slat = Sizes.coverSlat.toPx()
    var y = slat
    while (y < blind) {
        bar(colours.divider, y, line)
        y += slat
    }
    val rail = Sizes.coverRail.toPx()
    bar(colours.inkMuted, blind - rail, rail)
}
