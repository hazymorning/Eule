package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.Washes

/**
 * The top of a room under its top bar (components 4.5, screens 3.1): the name in `headingL`, up to
 * three lines, the meta line with the room [temperature] and [humidity] (each only when known), and
 * under it [content], the room-light bar when the room has lights. The room transition, which draws
 * the travelling name itself, places and hides the header's own through [nameModifier] and reads
 * its lines through [onNameLayout]. With a backdrop image ([hasImage]) the name sits low
 * in the sharp top, never higher than where the room-top text zone starts.
 */
@Composable
public fun RoomHeader(
    name: String,
    temperature: Double?,
    humidity: Int?,
    hasImage: Boolean,
    modifier: Modifier = Modifier,
    nameModifier: Modifier = Modifier,
    onNameLayout: (TextLayoutResult) -> Unit = {},
    content: (@Composable () -> Unit)? = null,
) {
    val palette = AppTheme.palette
    val locale = LocalConfiguration.current.locales[0]
    val temperatureText = temperature?.let { Formats.measuredTemperature(value = it, locale = locale) }
    val humidityText =
        humidity?.let { stringResource(R.string.room_humidity, Formats.percentage(value = it, locale = locale)) }
    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenMargin)
            .padding(top = if (hasImage) imageNameOffset() else Spacing.s2),
    ) {
        AppText(
            text = name,
            style = TextStyles.headingL,
            colour = { palette.onSurface },
            maxLines = 3,
            modifier = nameModifier.semantics { heading() },
            onTextLayout = onNameLayout,
        )
        if (temperatureText != null || humidityText != null) {
            // Temperature the lead, humidity the value (components 0.4); never cut.
            Spacer(Modifier.height(Spacing.s1))
            LeadAndValue(
                lead = temperatureText,
                value = humidityText,
                style = TextStyles.body,
                colour = { palette.onSurfaceMuted },
            )
        }
        if (content != null) {
            Spacer(Modifier.height(Spacing.s5))
            content()
        }
    }
}

// Sizes.roomTitleImageOffset under the top bar, or more where the status bar is short, so the name
// never starts above Washes.roomTopRampEnd of the sharp top, which begins at the window's top.
@Composable
private fun imageNameOffset(): Dp {
    val statusBar = with(LocalDensity.current) { WindowInsets.statusBars.getTop(this).toDp() }
    val zoneTop = Scrims.roomTopHeight * Washes.roomTopRampEnd
    return maxOf(a = Sizes.roomTitleImageOffset, b = zoneTop - statusBar - Sizes.topBarHeight)
}
