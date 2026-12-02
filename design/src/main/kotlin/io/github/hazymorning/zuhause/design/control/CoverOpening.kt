package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.animateFloatAsState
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
    val haptics = LocalHapticFeedback.current
    var dragged by remember { mutableStateOf<Float?>(null) }
    val animated by animateFloatAsState(fraction, Motion.state(), label = "opening")
    val shown = dragged ?: animated
    val change by rememberUpdatedState(onChange)
    val finished by rememberUpdatedState(onChangeFinished)
    val shape = RoundedCornerShape(Radii.block)
    val drag =
        if (onChange == null) {
            Modifier
        } else {
            Modifier.pointerInput(Unit) {
                val at = { y: Float -> (1f - y / size.height).coerceIn(minimumValue = 0f, maximumValue = 1f) }
                val end = {
                    dragged = null
                    finished()
                }
                detectVerticalDragGestures(onDragEnd = end, onDragCancel = end) { pointer, _ ->
                    val next = at(pointer.position.y)
                    val isEnd = next == 0f || next == 1f
                    if (isEnd && next != dragged) haptics.performHapticFeedback(HapticFeedbackType.SegmentFrequentTick)
                    dragged = next
                    change?.invoke(next)
                }
            }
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
                .drawBehind { drawBlind(colours, open = shown) },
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
