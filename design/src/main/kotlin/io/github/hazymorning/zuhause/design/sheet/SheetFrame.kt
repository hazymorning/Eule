package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges

/**
 * The one frame of every sheet: its head, with [title] and [subtitle], the star that pins the device when [pin] is
 * given and the close button, both round and of one size; under it [content] in a column, its blocks 20 dp apart. One
 * margin, [SheetMargin], runs around all of it, the same on all four sides, so that no sheet stands taller at its foot
 * than at its sides. Content taller than the sheet may grow scrolls under the head, which stays where it is, and fades
 * out where it meets the head or the sheet's foot.
 */
@Composable
public fun SheetFrame(
    title: String,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    pin: Pin? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val scroll = rememberScrollState()
    // What scrolls fades out under the head and at the foot, once it lies there.
    val fade = with(LocalDensity.current) { Sizes.scrollFade.toPx() }
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = SheetMargin, end = SheetMargin, top = SheetMargin, bottom = Spacing.m),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = type.title,
                    colour = colours.ink,
                    modifier = Modifier.semantics { heading() },
                )
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = type.body,
                        colour = colours.inkSecondary,
                        modifier = Modifier.padding(top = Spacing.xxs),
                    )
                }
            }
            if (pin != null) PinStar(pin)
            RoundButton(
                glyph = Glyph.Close,
                description = stringResource(R.string.control_close),
                onTap = onClose,
                tone = RoundTone.Quiet,
                size = Sizes.button,
                modifier = Modifier.testTag(TestTags.SHEET_CLOSE),
            )
        }
        Column(
            modifier =
            Modifier
                .weight(weight = 1f, fill = false)
                .fadingEdges(
                    topShown = { scroll.value / fade },
                    bottomShown = { (scroll.maxValue - scroll.value) / fade },
                )
                .verticalScroll(scroll)
                .padding(start = SheetMargin, end = SheetMargin, top = Spacing.s, bottom = SheetMargin),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
        ) {
            Enclosed(radius = Radii.sheet, inset = SheetMargin) { content() }
        }
    }
}

// The star beside the close button: soft accent while the device is among the favourites, quiet while it is not.
@Composable
private fun PinStar(pin: Pin) {
    RoundButton(
        glyph = Glyph.Star,
        description = stringResource(if (pin.isPinned) R.string.control_unpin else R.string.control_pin),
        onTap = { pin.onChange(!pin.isPinned) },
        tone = if (pin.isPinned) RoundTone.Soft else RoundTone.Quiet,
        size = Sizes.button,
    )
}

/**
 * The room between a sheet's edge and what it shows, on every side alike: the page's margin. What a sheet's last block
 * draws ends there too, so a block keeps no air of its own under it.
 */
public val SheetMargin: Dp = Spacing.page

/** The shape of a sheet: the large radius on every corner. */
public val SheetShape: RoundedCornerShape = RoundedCornerShape(Radii.sheet)
