package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.delay

/**
 * A slider under what it sets ([label]) and its value ([valueText]), the two on one line over its start and its end, in
 * the words of a sheet's rows: the label quiet, the value in the ink. Nothing stands beside the slider itself, so that
 * it takes the whole width. A colour-temperature track shows its range by its colours alone. A protected slider says
 * "Hold briefly" in its value's place after a short touch. While what it sets is idle (not [isActive]), such as a
 * speaker that plays nothing, its fill is quiet. [resolution] is the steps it sets, whole percents unless given.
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
    val colours = Zuhause.colours
    val type = Zuhause.type
    var isHintShown by rememberHint()
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Spacing.item),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(text = label, style = type.body, colour = colours.textSecondary, modifier = Modifier.weight(1f))
            Text(
                text = if (isHintShown) stringResource(R.string.control_hold_value, valueText) else valueText,
                style = type.body,
                colour = colours.textPrimary,
            )
        }
        Spacer(Modifier.height(Spacing.related))
        Slider(
            value = value,
            onValueChange = onValueChange,
            description = label,
            valueText = valueText,
            onValueChangeFinished = onValueChangeFinished,
            track = track,
            isProtected = isProtected,
            onShortTouch = { isHintShown = true },
            isEnabled = isEnabled,
            isActive = isActive,
            resolution = resolution,
        )
    }
}

/** A [level], such as a speaker's volume, as a slider under what it sets ([label]) and its value. */
@Composable
public fun LabelledSlider(label: String, level: SliderLevel, modifier: Modifier = Modifier, isActive: Boolean = true) {
    LabelledSlider(
        label = label,
        valueText = level.valueText,
        value = level.value,
        onValueChange = level.onChange,
        onValueChangeFinished = level.onChangeFinished,
        isProtected = level.isProtected,
        isActive = isActive,
        modifier = modifier,
    )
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
