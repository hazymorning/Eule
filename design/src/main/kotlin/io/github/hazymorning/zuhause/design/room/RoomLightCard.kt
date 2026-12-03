package io.github.hazymorning.zuhause.design.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.SliderSize
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * The room's lights as one, on an active card: their [count] ("3 of 3 on · 70 %"), All off while any is on and All on
 * while none is, and the brightness of them all.
 */
@Composable
public fun RoomLightCard(
    count: String,
    isAnyOn: Boolean,
    onAll: (on: Boolean) -> Unit,
    level: CardLevel,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val title = stringResource(R.string.room_light_title)
    Column(modifier = modifier.fillMaxWidth().raised(RoundedCornerShape(Radii.card)).padding(Spacing.inset)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.m)) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = type.section, colour = colours.ink)
                Text(
                    text = count,
                    style = type.status,
                    colour = colours.inkSecondary,
                    modifier = Modifier.padding(top = Spacing.xxs),
                )
            }
            TextLink(
                text = stringResource(if (isAnyOn) R.string.room_all_off else R.string.room_all_on),
                onTap = { onAll(!isAnyOn) },
            )
        }
        Slider(
            value = level.value,
            onValueChange = level.onChange,
            description = title,
            valueText = level.valueText,
            onValueChangeFinished = level.onChangeFinished,
            proportions = SliderSize.Sheet,
            modifier = Modifier.padding(top = Spacing.l).heldTouch(),
        )
    }
}
