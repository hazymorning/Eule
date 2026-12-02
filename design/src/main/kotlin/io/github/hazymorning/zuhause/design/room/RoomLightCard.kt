package io.github.hazymorning.zuhause.design.room

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.control.heldTouch
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * The room's lights as one: how many are on ([count]), "All off" while any is on, and the
 * brightness of them all with its value.
 */
@Composable
public fun RoomLightCard(
    count: String,
    isAnyOn: Boolean,
    onAllOff: () -> Unit,
    level: CardLevel,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val title = stringResource(R.string.room_light_title)
    val countColour by animateColorAsState(
        targetValue = if (isAnyOn) colours.accent else colours.inkMuted,
        animationSpec = Motion.state(),
        label = "count",
    )
    Column(modifier = modifier.fillMaxWidth().raised(RoundedCornerShape(Radii.card)).padding(Spacing.card)) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = type.name, colour = colours.ink)
                Text(
                    text = count,
                    style = type.status,
                    colour = countColour,
                    modifier = Modifier.padding(top = Spacing.status),
                )
            }
            AnimatedVisibility(visible = isAnyOn, enter = fadeIn(Motion.fade()), exit = fadeOut(Motion.fade())) {
                Chip(text = stringResource(R.string.room_all_off), onTap = onAllOff)
            }
        }
        SliderRow(
            level = level,
            description = title,
            trackHeight = Sizes.trackLarge,
            modifier = Modifier.padding(top = Spacing.cardBody).heldTouch(),
        )
    }
}
