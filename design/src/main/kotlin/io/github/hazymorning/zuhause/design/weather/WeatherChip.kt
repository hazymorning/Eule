package io.github.hazymorning.zuhause.design.weather

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The weather now, small, at the end of Home's head: the [glyph] of the weather, large and alive, beside the
 * [temperature] outside, on a capsule of the weather's [tone], the one face with a colour of its own, which turns with
 * the weather. A tap opens the weather ([onTap]); a screen reader reads it as [description] says it.
 */
@Composable
public fun WeatherChip(
    temperature: String,
    glyph: Glyph,
    tone: WeatherTone,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    val face by animateColorAsState(colours.weather(tone), Motion.weather(), label = "weather")
    Row(
        modifier =
        modifier
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clearAndSetSemantics { contentDescription = description }
            .face(face, CircleShape)
            .padding(start = Spacing.m, top = Spacing.s, end = Spacing.l, bottom = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s),
    ) {
        WeatherIcon(glyph = glyph, tint = colours.textPrimary, size = Sizes.nowGlyph)
        Text(text = temperature, style = Zuhause.type.title, colour = colours.textPrimary, maxLines = 1)
    }
}
