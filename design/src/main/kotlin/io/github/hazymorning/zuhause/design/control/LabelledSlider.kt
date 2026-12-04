package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import kotlinx.coroutines.delay

/**
 * A slider under its [label] and [valueText], as a sheet has it. The colour-temperature track names its ends under
 * them ([startLabel], [endLabel]; Warm and Daylight unless given). A protected slider says "Hold briefly" beside its
 * value after a short touch. [face] is the surface it lies on; [resolution] the steps it sets, whole percents unless
 * given.
 */
@Composable
public fun LabelledSlider(
    label: String,
    valueText: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    onValueChangeFinished: () -> Unit = {},
    track: SliderTrack = SliderTrack.Level,
    isProtected: Boolean = false,
    isEnabled: Boolean = true,
    startLabel: String? = null,
    endLabel: String? = null,
    face: Color = Zuhause.colours.surfaceElevated,
    resolution: Int = PERCENTS,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    var isHintShown by rememberHint()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(text = label, style = type.label, colour = colours.inkSecondary, modifier = Modifier.weight(1f))
            Text(
                text = if (isHintShown) stringResource(R.string.control_hold_value, valueText) else valueText,
                style = type.label,
                colour = if (isHintShown) colours.accent else colours.ink,
            )
        }
        Spacer(Modifier.height(Spacing.m))
        Slider(
            value = value,
            onValueChange = onValueChange,
            description = label,
            valueText = valueText,
            onValueChangeFinished = onValueChangeFinished,
            track = track,
            proportions = SliderSize.Sheet,
            face = face,
            isProtected = isProtected,
            onShortTouch = { isHintShown = true },
            isEnabled = isEnabled,
            resolution = resolution,
        )
        if (track == SliderTrack.Kelvin) {
            // Each end has half the width, so that at a large font scale both wrap alike instead of one squeezing the
            // other. The names end on their baseline, so the room under them is measured from their letters.
            Row(
                modifier = Modifier.fillMaxWidth().endingOnWords().padding(top = Spacing.m),
                horizontalArrangement = Arrangement.spacedBy(Spacing.m),
            ) {
                Text(
                    text = startLabel ?: stringResource(R.string.control_kelvin_warm),
                    style = type.small,
                    colour = colours.inkTertiary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = endLabel ?: stringResource(R.string.control_kelvin_daylight),
                    style = type.small,
                    colour = colours.inkTertiary,
                    modifier = Modifier.weight(1f),
                    align = TextAlign.End,
                )
            }
        }
    }
}

/** Whether the "Hold briefly" hint of a protected slider shows; it goes by itself after a moment. */
@Composable
internal fun rememberHint(): MutableState<Boolean> {
    val shown = remember { mutableStateOf(false) }
    LaunchedEffect(shown.value) {
        if (shown.value) {
            delay(Motion.hintDuration)
            shown.value = false
        }
    }
    return shown
}
