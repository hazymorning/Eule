package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/** A short action as a rounded label; at least 48 dp to touch. */
@Composable
public fun Chip(text: String, onTap: () -> Unit, modifier: Modifier = Modifier, tone: ChipTone = ChipTone.Soft) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.chip)
    val (background, content) =
        when (tone) {
            ChipTone.Soft -> colours.accentSoft to colours.accent
            ChipTone.Solid -> colours.accent to colours.onAccent
            ChipTone.Quiet -> colours.surfaceMuted to colours.ink
        }
    Text(
        text = text,
        style = Zuhause.type.chip,
        colour = content,
        maxLines = 1,
        modifier =
        modifier
            .tappable(onTap = onTap)
            .background(color = background, shape = shape)
            .padding(horizontal = Spacing.chipHorizontal, vertical = Spacing.chipVertical),
    )
}

/** A text action beside a section header: accent when it acts, muted when it is the quieter choice. */
@Composable
public fun TextLink(text: String, onTap: () -> Unit, modifier: Modifier = Modifier, isMuted: Boolean = false) {
    val colours = Zuhause.colours
    Text(
        text = text,
        style = Zuhause.type.chip,
        colour = if (isMuted) colours.inkMuted else colours.accent,
        maxLines = 1,
        modifier = modifier.tappable(onTap = onTap),
    )
}
