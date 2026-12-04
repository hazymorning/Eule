package io.github.hazymorning.zuhause.design.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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

/**
 * The opaque header of edit mode over a screen, as a sub view's header: back when [onBack] is given, the [title],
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
            .background(colours.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Spacing.page, vertical = Spacing.m),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        if (onBack != null) {
            RoundButton(
                glyph = Glyph.ChevronLeft,
                description = stringResource(R.string.control_back),
                onTap = onBack,
                tone = RoundTone.Quiet,
                size = Sizes.headerButton,
            )
        }
        Text(
            text = title,
            style = Zuhause.type.title,
            colour = colours.textPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        EditActions(canUndo = canUndo, onUndo = onUndo, onDone = onDone)
    }
}

/**
 * The opaque head of a tab in edit mode, laid out as the tab's own head: [title] large and bold with Undo and Done at
 * its end, and under it, in the second ink, what to do there ([hint]).
 */
@Composable
public fun EditTabHeader(
    title: String,
    hint: String,
    canUndo: Boolean,
    onUndo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.bg)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(start = Spacing.page, end = Spacing.page, top = Spacing.m, bottom = Spacing.l),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
            Text(
                text = title,
                style = Zuhause.type.display,
                colour = colours.textPrimary,
                maxLines = 1,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
            EditActions(canUndo = canUndo, onUndo = onUndo, onDone = onDone)
        }
        EditHint(text = hint, modifier = Modifier.padding(top = Spacing.xs))
    }
}

/** What to do in edit mode, in plain words, in the second ink. */
@Composable
public fun EditHint(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = Zuhause.type.body, colour = Zuhause.colours.textSecondary, modifier = modifier)
}

/** Undo, which rests while there is nothing to undo, and Done, the way out of edit mode, side by side. */
@Composable
public fun EditActions(canUndo: Boolean, onUndo: () -> Unit, onDone: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        RoundButton(
            glyph = Glyph.Undo,
            description = stringResource(R.string.control_undo),
            onTap = onUndo,
            tone = RoundTone.Quiet,
            size = Sizes.headerButton,
            isEnabled = canUndo,
        )
        // Done as tall as Undo beside it, so that the two read as one row.
        Chip(
            text = stringResource(R.string.control_done),
            onTap = onDone,
            tone = ChipTone.Inverted,
            modifier = Modifier.testTag(TestTags.EDIT_DONE).heightIn(min = Sizes.headerButton),
        )
    }
}
