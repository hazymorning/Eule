package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.handleInset
import io.github.hazymorning.zuhause.design.control.sliderDrag
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.trackTime
import io.github.hazymorning.zuhause.design.trackTimeLeft
import kotlin.math.floor

/**
 * How far a track has played, as music players show it under the title: the bar from its start to its end, the time
 * played under its start and the time left under its end ("1:23", "−2:45"). [elapsed] and [duration] are in seconds.
 * With [onSeek] the bar is a thin slider with a thumb that grows under the finger: a drag or a tap takes the times
 * along and seeks once let go, and the bar stays where it was let go until [elapsed] follows; without [onSeek] it only
 * shows.
 */
@Composable
public fun TrackProgress(
    elapsed: Double,
    duration: Double,
    modifier: Modifier = Modifier,
    onSeek: ((Double) -> Unit)? = null,
) {
    val colours = Zuhause.colours
    var dragged by remember { mutableStateOf<Float?>(null) }
    var letGo by remember { mutableStateOf<Pair<Double, Float>?>(null) }
    val fraction =
        dragged
            ?: letGo?.takeIf { (from) -> from == elapsed }?.second
            ?: (elapsed / duration).toFloat().coerceIn(minimumValue = 0f, maximumValue = 1f)
    val played = floor(fraction * duration).toLong()
    val total = floor(duration).toLong()
    val description = stringResource(R.string.media_position)
    val valueText = stringResource(R.string.media_position_value, Formats.trackTime(played), Formats.trackTime(total))
    val meaning =
        Modifier.semantics(mergeDescendants = true) {
            contentDescription = description
            stateDescription = valueText
            progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
        }
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
        if (onSeek == null) {
            Bar(fraction = fraction, thumb = null, modifier = meaning)
        } else {
            val change = { to: Float -> dragged = to }
            val finish = {
                dragged?.let { target ->
                    letGo = elapsed to target
                    onSeek(target * duration)
                }
                dragged = null
            }
            var isDragging by remember { mutableStateOf(false) }
            val thumb by animateDpAsState(
                targetValue = if (isDragging) Sizes.seekThumbHeld else Sizes.seekThumb,
                animationSpec = Motion.state(),
                label = "thumb",
            )
            val drag =
                Modifier.sliderDrag(
                    value = fraction,
                    isProtected = false,
                    onValueChange = change,
                    onValueChangeFinished = finish,
                    onShortTouch = {},
                    onDragging = { isDragging = it },
                )
            val adjust =
                Modifier.semantics {
                    setProgress { target ->
                        change(target.coerceIn(minimumValue = 0f, maximumValue = 1f))
                        finish()
                        true
                    }
                }
            Bar(fraction = fraction, thumb = thumb, modifier = drag.then(adjust).then(meaning))
        }
        Row(modifier = Modifier.fillMaxWidth().clearAndSetSemantics {}) {
            Text(
                text = Formats.trackTime(played),
                style = Zuhause.type.small,
                colour = colours.inkMuted,
                modifier = Modifier.weight(1f),
            )
            Text(text = Formats.trackTimeLeft(total - played), style = Zuhause.type.small, colour = colours.inkMuted)
        }
    }
}

// The thin bar, its fill up to the round [thumb] of a track that can be sought; as tall as the thumb held, and Compose
// widens its touch area to 48 dp. The thumb's centre keeps the slider's inset from either end.
@Composable
private fun Bar(fraction: Float, thumb: Dp?, modifier: Modifier) {
    val colours = Zuhause.colours
    Canvas(modifier = modifier.fillMaxWidth().height(Sizes.seekThumbHeld)) {
        val height = Sizes.track.toPx()
        val top = (size.height - height) / 2
        val radius = CornerRadius(height / 2)
        val inset = handleInset()
        val reach = inset + (size.width - inset * 2).coerceAtLeast(minimumValue = 0f) * fraction
        drawRoundRect(
            color = colours.iconWell,
            topLeft = Offset(x = 0f, y = top),
            size = Size(width = size.width, height = height),
            cornerRadius = radius,
        )
        drawRoundRect(
            color = colours.accent,
            topLeft = Offset(x = 0f, y = top),
            size = Size(width = reach, height = height),
            cornerRadius = radius,
        )
        if (thumb != null) {
            drawCircle(color = colours.accent, radius = thumb.toPx() / 2, center = Offset(x = reach, y = center.y))
        }
    }
}
