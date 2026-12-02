package io.github.hazymorning.zuhause.design.media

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
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.Slider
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
 * With [onSeek] the bar is a slider: a drag or a tap takes the times along and seeks once let go, and the bar stays
 * where it was let go until [elapsed] follows; without [onSeek] it only shows.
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
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
        if (onSeek == null) {
            PlayedLine(
                fraction = fraction,
                modifier =
                Modifier.semantics {
                    contentDescription = description
                    stateDescription = valueText
                    progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
                },
            )
        } else {
            Slider(
                value = fraction,
                onValueChange = { dragged = it },
                description = description,
                valueText = valueText,
                onValueChangeFinished = {
                    dragged?.let { target ->
                        letGo = elapsed to target
                        onSeek(target * duration)
                    }
                    dragged = null
                },
            )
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

// The bar of a track that cannot be sought: the slider's track and fill, without a thumb.
@Composable
private fun PlayedLine(fraction: Float, modifier: Modifier) {
    val colours = Zuhause.colours
    Canvas(modifier = modifier.fillMaxWidth().height(Sizes.track)) {
        val radius = CornerRadius(size.height / 2)
        drawRoundRect(color = colours.iconWell, cornerRadius = radius)
        val played = Size(width = size.width * fraction, height = size.height)
        drawRoundRect(color = colours.accent, size = played, cornerRadius = radius)
    }
}
