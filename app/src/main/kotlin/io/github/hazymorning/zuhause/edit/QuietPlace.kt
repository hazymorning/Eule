package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A place on a page in edit mode where something is still to come: a quiet face as tall as a scene's tile and as wide
 * as what it stands in, which says what comes there ([text]), after its [glyph] where it has one.
 */
@Composable
internal fun QuietPlace(text: String, modifier: Modifier = Modifier, glyph: Glyph? = null) {
    val colours = Zuhause.colours
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(Sizes.tileScene)
            .background(colours.surfaceOff, RoundedCornerShape(Radii.card)),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.related),
        ) {
            if (glyph != null) GlyphIcon(glyph = glyph, tint = colours.textSecondary, size = Sizes.iconSmall)
            Text(text = text, style = Zuhause.type.label, colour = colours.textSecondary)
        }
    }
}

/**
 * The place of a new section, after a page's last section in edit mode. A tap opens New section ([onTap]), which names
 * it, adds it at a room's end or on Home before the forecast where that ends Home, and goes on to what it holds.
 */
@Composable
internal fun NewSectionPlace(onTap: () -> Unit, modifier: Modifier = Modifier) {
    QuietPlace(
        text = stringResource(R.string.edit_new_section),
        glyph = Glyph.Plus,
        modifier = modifier.padding(horizontal = Spacing.page).tappable(onTap = onTap),
    )
}
