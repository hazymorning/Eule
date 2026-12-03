package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What a sheet shows: the handle, [title] and [subtitle], the star that pins the device when [pin] is given and the
 * close button, both round and of one size, then [content] in a column with the sheet's margins, its blocks 20 dp
 * apart. It scrolls when taller than the screen allows.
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
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(
                start = Spacing.page,
                end = Spacing.page,
                top = Spacing.m,
                bottom = Spacing.section,
            ),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
    ) {
        Box(
            modifier =
            Modifier
                .align(Alignment.CenterHorizontally)
                .size(width = Sizes.handleWidth, height = Sizes.handleHeight)
                .background(colours.inkTertiary.copy(alpha = Alphas.handle), CircleShape),
        )
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.xxs),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = type.sheetTitle,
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
        content()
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

/** The shape of a sheet: rounded at the top only. */
public val SheetShape: RoundedCornerShape = RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
