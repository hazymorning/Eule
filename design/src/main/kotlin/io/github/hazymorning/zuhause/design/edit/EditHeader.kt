package io.github.hazymorning.zuhause.design.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The frosted header of edit mode over a screen, as a sub view's header: back when [onBack] is given, the [title],
 * then Undo and Done.
 */
@Composable
public fun EditHeader(
    title: String,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.bar)
            .hairline(colours.divider, isTop = false)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Spacing.page, vertical = Spacing.headerVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.headerTitle),
    ) {
        if (onBack != null) {
            RoundButton(
                glyph = Glyph.Back,
                description = stringResource(R.string.control_back),
                onTap = onBack,
                tone = RoundTone.Muted,
                size = Sizes.header,
            )
        }
        Text(
            text = title,
            style = Zuhause.type.title,
            colour = colours.ink,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        EditActions(canUndo = canUndo, onUndo = onUndo, onDone = onDone)
    }
}

/** Undo, which rests while there is nothing to undo, and Done, the way out of edit mode, side by side. */
@Composable
public fun EditActions(canUndo: Boolean, onUndo: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        RoundButton(
            glyph = Glyph.Undo,
            description = stringResource(R.string.control_undo),
            onTap = onUndo,
            tone = RoundTone.Muted,
            size = Sizes.header,
            isEnabled = canUndo,
        )
        Chip(
            text = stringResource(R.string.control_done),
            onTap = onDone,
            tone = ChipTone.Solid,
            modifier = Modifier.testTag(TestTags.EDIT_DONE),
        )
    }
}
