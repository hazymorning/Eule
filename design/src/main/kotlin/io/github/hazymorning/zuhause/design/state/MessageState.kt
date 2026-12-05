package io.github.hazymorning.zuhause.design.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * An empty or failed place, said calmly: the [glyph] in a tone-in-tone disc, [title], [message] and an optional
 * [action]; no title where what heads the place says it already, as a sheet's head does. [isError] tints the glyph in
 * the warning red. It keeps no air above or below it: a page gives it the room it stands in, a sheet its margin.
 */
@Composable
public fun MessageState(
    glyph: Glyph,
    title: String?,
    message: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    isError: Boolean = false,
) {
    val colours = Zuhause.colours
    Column(
        modifier = modifier.fillMaxWidth().padding(horizontal = Spacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        Box(
            modifier =
            Modifier
                .size(Sizes.stepper)
                .background(Zuhause.controlFace, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            GlyphIcon(glyph = glyph, tint = if (isError) colours.warning else colours.textSecondary, size = Sizes.stateIcon)
        }
        if (title != null) {
            Text(
                text = title,
                style = Zuhause.type.label,
                colour = colours.textPrimary,
                align = TextAlign.Center,
                modifier = Modifier.padding(top = Spacing.m),
            )
        }
        Text(
            text = message,
            style = Zuhause.type.body,
            colour = colours.textSecondary,
            align = TextAlign.Center,
            modifier = if (title == null) Modifier.padding(top = Spacing.m) else Modifier,
        )
        if (action != null) Chip(text = action, onTap = onAction, modifier = Modifier.padding(top = Spacing.m))
    }
}
