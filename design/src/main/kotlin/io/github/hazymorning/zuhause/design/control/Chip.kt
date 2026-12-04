package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable

/** A short action as a rounded label, such as "Check" for updates; made taller, its label stays in its middle. */
@Composable
public fun Chip(text: String, onTap: () -> Unit, modifier: Modifier = Modifier, tone: ChipTone = ChipTone.Quiet) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(concentric(Radii.key))
    val (background, content) =
        when (tone) {
            ChipTone.Quiet -> Zuhause.controlFace to colours.textPrimary
            ChipTone.Solid -> colours.accent to colours.onAccent
            ChipTone.Inverted -> colours.textPrimary to colours.bg
        }
    Text(
        text = text,
        style = Zuhause.type.label,
        colour = content,
        maxLines = 1,
        modifier =
        modifier
            .tappable(onTap = onTap)
            .background(color = background, shape = shape)
            .padding(horizontal = Spacing.m, vertical = Spacing.s)
            .wrapContentHeight(),
    )
}

/**
 * A text action beside a title: in the primary ink when it acts on devices ("All off"), the secondary when it only
 * changes the view ("All"); a text is never in the accent. Its words sit flush with the line they end on; its touch
 * area reaches past them on both sides and fills the height of a section's title row.
 */
@Composable
public fun TextLink(text: String, onTap: () -> Unit, modifier: Modifier = Modifier, isMuted: Boolean = false) {
    val colours = Zuhause.colours
    Text(
        text = text,
        style = Zuhause.type.label,
        colour = if (isMuted) colours.textSecondary else colours.textPrimary,
        maxLines = 1,
        modifier =
        modifier
            .offset(x = Spacing.s)
            .heightIn(min = Sizes.titleRow)
            .tappable(onTap = onTap)
            .wrapContentHeight()
            .padding(horizontal = Spacing.s),
    )
}

/**
 * A quiet text in the middle of the page under a list cut short, such as "More favourites", that unfolds the rest, and
 * once they show folds them back. It touches as a whole touch target tall, its words with room on either side.
 */
@Composable
public fun FoldLink(text: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Text(
            text = text,
            style = Zuhause.type.label,
            colour = Zuhause.colours.textSecondary,
            maxLines = 1,
            modifier =
            Modifier
                .heightIn(min = Sizes.touch)
                .tappable(onTap = onTap)
                .wrapContentHeight()
                .padding(horizontal = Spacing.l),
        )
    }
}
