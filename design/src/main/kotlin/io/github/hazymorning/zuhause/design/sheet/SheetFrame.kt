package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.fadingEdges
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The one frame of every sheet: its head, with [title] and [subtitle], the star that pins the device when [pin] is
 * given and the close button, both round and of one size; under it [content] in a column, its blocks 20 dp apart; the
 * sheet's margin on every side. Content taller than the sheet may grow scrolls under the head, which stays where it
 * is, and fades out where it meets the head or the sheet's foot; a hairline sets the head apart while anything lies
 * scrolled under it.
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
    val rule by animateFloatAsState(if (scroll.canScrollBackward) 1f else 0f, Motion.fade(), label = "rule")
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .hairline(colours.hairline.copy(alpha = colours.hairline.alpha * rule), isTop = false)
                .padding(start = Spacing.page, end = Spacing.page, top = Spacing.page, bottom = Spacing.m),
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
                .padding(start = Spacing.page, end = Spacing.page, top = Spacing.s, bottom = Spacing.xxl),
            verticalArrangement = Arrangement.spacedBy(Spacing.xl),
            content = content,
        )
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

/** The shape of a sheet: the large radius on every corner. */
public val SheetShape: RoundedCornerShape = RoundedCornerShape(Radii.sheet)
