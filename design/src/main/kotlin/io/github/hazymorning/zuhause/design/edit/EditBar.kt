package io.github.hazymorning.zuhause.design.edit

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.ActionKey
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.translucentFace

/**
 * The bar of edit mode, docked where the player is otherwise: what adds to the page ([onAdd], none on a page that
 * takes nothing), Undo, which rests while there is nothing to undo, and Done, the way out. While something is held
 * that can be taken off its page ([target]), the whole bar is the place to set it down, and says so; it takes the
 * primary ink once what is held is over it. Its face is the docked player's.
 */
@Composable
public fun EditBar(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onAdd: (() -> Unit)? = null,
    target: RemoveTarget = LocalRemoveTarget.current,
) {
    val colours = Zuhause.colours
    val over by animateColorAsState(
        if (target.isOver) colours.textPrimary else colours.textPrimary.copy(alpha = 0f),
        Motion.state(),
        label = "over",
    )
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .onGloballyPositioned { target.bounds = it.boundsInWindow() }
            .translucentFace(tone = colours.dock, opacity = Alphas.dock)
            .drawBehind { drawRect(over) }
            .padding(horizontal = Spacing.page, vertical = Sizes.navigationInset)
            .heightIn(min = Sizes.headerButton),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = target.isOffered, animationSpec = Motion.fade(), label = "bar") { isTarget ->
            if (isTarget) {
                SetDownHere(isOver = target.isOver)
            } else {
                OnSurface { Actions(canUndo = canUndo, onUndo = onUndo, onDone = onDone, onAdd = onAdd) }
            }
        }
    }
}

@Composable
private fun Actions(canUndo: Boolean, onUndo: () -> Unit, onDone: () -> Unit, onAdd: (() -> Unit)?) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        if (onAdd != null) {
            ActionKey(
                glyph = Glyph.Plus,
                label = stringResource(R.string.edit_add),
                onTap = onAdd,
                modifier = Modifier.testTag(TestTags.EDIT_ADD),
            )
        }
        Spacer(Modifier.weight(1f))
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

// What the bar says while it is the place to set something down: in the page's ink once what is held is over it, as
// the bar then is the primary ink.
@Composable
private fun SetDownHere(isOver: Boolean) {
    val colours = Zuhause.colours
    val ink by animateColorAsState(if (isOver) colours.bg else colours.textPrimary, Motion.state(), label = "ink")
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.headerButton),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item, Alignment.CenterHorizontally),
    ) {
        GlyphIcon(glyph = Glyph.Minus, tint = ink, size = Sizes.iconSmall)
        Text(text = stringResource(R.string.edit_remove_here), style = Zuhause.type.label, colour = ink, maxLines = 1)
    }
}
