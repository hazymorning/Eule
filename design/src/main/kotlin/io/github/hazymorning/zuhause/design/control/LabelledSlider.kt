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
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.delay

/**
 * A slider under its [label] and [valueText]. The colour-temperature track says Warm and Daylight
 * under its ends. A protected slider says "Hold briefly" beside its value after a short touch.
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
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    var isHintShown by rememberHint()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(text = label, style = type.label, colour = colours.inkMuted, modifier = Modifier.weight(1f))
            Text(
                text = if (isHintShown) stringResource(R.string.control_hold_value, valueText) else valueText,
                style = type.value,
                colour = if (isHintShown) colours.accent else colours.ink,
            )
        }
        Spacer(Modifier.height(Spacing.label))
        Slider(
            value = value,
            onValueChange = onValueChange,
            description = label,
            valueText = valueText,
            onValueChangeFinished = onValueChangeFinished,
            track = track,
            trackHeight = if (track == SliderTrack.Kelvin) Sizes.trackKelvin else Sizes.trackLarge,
            isProtected = isProtected,
            onShortTouch = { isHintShown = true },
            isEnabled = isEnabled,
        )
        if (track == SliderTrack.Kelvin) {
            Row(modifier = Modifier.fillMaxWidth().padding(top = Spacing.buttons)) {
                Text(
                    text = stringResource(R.string.control_kelvin_warm),
                    style = type.hint,
                    colour = colours.inkMuted,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = stringResource(R.string.control_kelvin_daylight),
                    style = type.hint,
                    colour = colours.inkMuted,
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
