package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * Warmer or Cooler in the climate sheet (components 8.5): an action, never lit, with icon and text in
 * a row. Disabled at the control's limit. [description] says what it sets ("Warmer, sets 21.5 degrees").
 */
@Composable
internal fun StepTile(
    text: String,
    @DrawableRes icon: Int,
    onTap: () -> Unit,
    isEnabled: Boolean,
    description: String?,
    modifier: Modifier = Modifier,
) {
    ChoiceTile(
        isLit = false,
        onTap = onTap,
        height = Sizes.choiceTileHeight,
        modifier = modifier,
        isEnabled = isEnabled,
        description = description,
    ) { content ->
        Row(
            Modifier.padding(horizontal = Spacing.s4, vertical = Spacing.s2),
            horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon = icon, size = scaledIconSize(IconSizes.wide), colour = content.icon, description = null)
            AppText(text = text, style = TextStyles.strong, colour = content.text, maxLines = 2)
        }
    }
}
