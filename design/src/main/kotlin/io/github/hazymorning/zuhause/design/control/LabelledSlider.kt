package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * A slider under what it sets ([label]), named as every control is ([Labelled]), where the screen does not say it
 * otherwise, such as a setting's: the slider shows its value itself ([valueText]). A protected slider says "Hold
 * briefly" in its value's place after a short touch. While what it sets is idle (not [isActive]), its fill is quiet.
 * [resolution] is the steps it sets, whole percents unless given.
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
    isActive: Boolean = true,
    resolution: Int = PERCENTS,
) {
    Labelled(label = label, modifier = modifier) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            description = label,
            valueText = valueText,
            onValueChangeFinished = onValueChangeFinished,
            track = track,
            isProtected = isProtected,
            isEnabled = isEnabled,
            isActive = isActive,
            resolution = resolution,
        )
    }
}
