package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The bar at the bottom of a screen in edit mode (components 8.14). It rises from below while
 * [isEditing]. Its entries are those whose callback is given, in this order: New room, Add card,
 * New group, Backdrop, Reset, Reset room, Settings (Home: Add card, Backdrop, Reset, Settings; a
 * room: Add card, New group, Backdrop, Reset room; All rooms: New room, Reset). While [undoLine]
 * is set ("Living Room reset"), a line above the entries offers Undo; the caller clears it after
 * `Timing.undoDwell` or with the next change. From `TextStyles.scaleOneColumn` the entries stand
 * two to a row.
 */
@Composable
public fun EditBar(
    isEditing: Boolean,
    undoLine: String?,
    onUndo: () -> Unit,
    modifier: Modifier = Modifier,
    onNewRoom: (() -> Unit)? = null,
    onAddCard: (() -> Unit)? = null,
    onNewGroup: (() -> Unit)? = null,
    onBackdrop: (() -> Unit)? = null,
    onReset: (() -> Unit)? = null,
    onResetRoom: (() -> Unit)? = null,
    onSettings: (() -> Unit)? = null,
) {
    AnimatedVisibility(
        visible = isEditing,
        modifier = modifier,
        enter = slideInVertically(Motion.editEnter()) { it },
        exit = slideOutVertically(Motion.editEnter()) { it },
    ) {
        val palette = AppTheme.palette
        Column(
            Modifier
                .fillMaxWidth()
                .background(color = palette.surfaceSheet, shape = barShape)
                .padding(top = Spacing.s2, bottom = Spacing.s2)
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            UndoLine(text = undoLine, onUndo = onUndo)
            val count =
                listOfNotNull(onNewRoom, onAddCard, onNewGroup, onBackdrop, onReset, onResetRoom, onSettings).size
            TileGrid(
                columns = listOf(columnsAtScale(normal = count, large = 2)),
                gap = Dp.Hairline,
                modifier = Modifier.padding(horizontal = Spacing.screenMargin),
            ) {
                onNewRoom?.let { Entry(R.drawable.icon_add, stringResource(R.string.edit_new_room), it) }
                onAddCard?.let { Entry(R.drawable.icon_add, stringResource(R.string.edit_add_card), it) }
                onNewGroup?.let { Entry(R.drawable.icon_add, stringResource(R.string.edit_new_group), it) }
                onBackdrop?.let { Entry(R.drawable.icon_backdrop, stringResource(R.string.edit_backdrop), it) }
                onReset?.let { Entry(R.drawable.icon_reset, stringResource(R.string.edit_reset), it) }
                onResetRoom?.let { Entry(R.drawable.icon_reset, stringResource(R.string.edit_reset_room), it) }
                onSettings?.let { Entry(R.drawable.icon_settings, stringResource(R.string.edit_settings), it) }
            }
        }
    }
}

// The line keeps its last text while it closes.
@Composable
private fun UndoLine(text: String?, onUndo: () -> Unit) {
    val palette = AppTheme.palette
    var shown by remember { mutableStateOf(text) }
    if (text != null) shown = text
    AnimatedVisibility(
        visible = text != null,
        enter = expandVertically(Motion.undoLine()) + fadeIn(Motion.undoLine()),
        exit = shrinkVertically(Motion.undoLine()) + fadeOut(Motion.undoLine()),
    ) {
        val divider =
            Modifier.drawBehind {
                val y = size.height - Strokes.hairline.toPx() / 2
                drawLine(
                    color = palette.hairline,
                    start = Offset(x = 0f, y = y),
                    end = Offset(x = size.width, y = y),
                    strokeWidth = Strokes.hairline.toPx(),
                )
            }
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.buttonHeight)
                .then(divider)
                .padding(start = Spacing.screenMargin, end = Spacing.s2)
                .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AppText(
                text = shown.orEmpty(),
                style = TextStyles.body,
                colour = palette.onSurface,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            TextLink(
                text = stringResource(R.string.edit_undo),
                onTap = onUndo,
                leadingIcon = R.drawable.icon_undo,
                haptic = Haptics.undo,
            )
        }
    }
}

@Composable
private fun Entry(@DrawableRes icon: Int, name: String, onTap: () -> Unit) {
    val palette = AppTheme.palette
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val shape = RoundedCornerShape(Radii.field)
    val tap =
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            onClick = onTap,
        )
    val pressedFill =
        Modifier.drawBehind {
            val fill = pressed()
            if (fill > 0f) {
                drawOutline(
                    outline = shape.createOutline(size = size, layoutDirection = layoutDirection, density = this),
                    color = palette.surfaceField.copy(alpha = fill),
                )
            }
        }
    Column(
        Modifier
            .heightIn(min = Sizes.editBarEntry)
            .touchTargetOutline()
            .then(pressedFill)
            .then(tap)
            .padding(horizontal = Spacing.s1, vertical = Spacing.s2),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s1, Alignment.CenterVertically),
    ) {
        Icon(icon = icon, size = scaledIconSize(IconSizes.card), colour = palette.onSurface, description = null)
        AppText(
            text = name,
            style = TextStyles.small.copy(textAlign = TextAlign.Center),
            colour = palette.onSurface,
            maxLines = 2,
        )
    }
}

private val barShape = RoundedCornerShape(topStart = Radii.sheet, topEnd = Radii.sheet)
