package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * A server found on the network, on Connect (components 8.17): its home name over its address, a
 * check and the selection ring when [isSelected]. TalkBack reads it as one of a set.
 */
@Composable
public fun ServerRow(
    homeName: String,
    address: String,
    isSelected: Boolean,
    onSelect: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val shape = RoundedCornerShape(Radii.card)
    val ring =
        Modifier.selectionRing(
            isSelected = isSelected,
            colour = palette.selection,
            gap = palette.backdropBottom,
            radius = Radii.card,
        )
    val select =
        Modifier.selectable(
            selected = isSelected,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.RadioButton,
            onClick = onSelect,
        )
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.serverRowHeight)
            .then(ring)
            .surfaceFill(shape) { lerp(start = palette.surface, stop = palette.surfacePressed, fraction = pressed()) }
            .then(select)
            .padding(Spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // From scaleOneColumn the disc is dropped, so the text keeps its width (components 0.7).
        if (TextStyles.fontScale < TextStyles.scaleOneColumn) IconDisc(icon = R.drawable.icon_server)
        Column(Modifier.weight(1f)) {
            AppText(text = homeName, style = TextStyles.strong, colour = palette.onSurface, maxLines = 2)
            AppText(
                text = Formats.address(address),
                style = TextStyles.support,
                colour = palette.onSurfaceMuted,
                maxLines = 2,
            )
        }
        if (isSelected) {
            Icon(
                icon = R.drawable.icon_check,
                size = scaledIconSize(IconSizes.card),
                colour = palette.selection,
                description = null,
            )
        }
    }
}

/** A 48 dp disc in `surfaceField` holding an icon of 24 dp: a found server, a search result. */
@Composable
internal fun IconDisc(icon: Int, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Box(
        modifier
            .size(TouchTargets.min)
            .drawBehind { drawCircle(palette.surfaceField) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon = icon, size = scaledIconSize(IconSizes.card), colour = palette.onSurface, description = null)
    }
}
