package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets
import io.github.hazymorning.zuhause.design.sectionSpec

/**
 * The heading of a group in a room (components 4.7): its [name] in `section`, muted, up to two lines,
 * `Spacing.sectionGap` above it and `Spacing.headingToContent` to the cards. In edit mode the name is
 * followed by the rename mark, and a tap on it turns it into a field in place: the name is stored
 * through [onRename] when the field loses focus or on Done, and an empty name ("") restores the
 * automatic one. The grip at the end moves the group by a vertical drag ([onPickUp], [onMove] in px,
 * [onDrop]). TalkBack offers Rename, Move up and Move down; [onMoveUp] and [onMoveDown] are null for
 * the first and the last group.
 */
@Suppress("LongParameterList") // The heading takes the edit actions of components 4.7 one by one.
@Composable
public fun GroupHeading(
    name: String,
    isEditing: Boolean,
    onRename: (String) -> Unit,
    onPickUp: () -> Unit,
    onMove: (Float) -> Unit,
    onDrop: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    GroupHeadingContent(
        name = name,
        isEditing = isEditing,
        onRename = onRename,
        grip = GroupGripActions(onPickUp = onPickUp, onMove = onMove, onDrop = onDrop),
        onMoveUp = onMoveUp,
        onMoveDown = onMoveDown,
        modifier = modifier,
    )
}

/** What the grip does: pick the group up, move it by px, drop it. */
internal data class GroupGripActions(val onPickUp: () -> Unit, val onMove: (Float) -> Unit, val onDrop: () -> Unit)

/** [GroupHeading], with the field already open while [isRenamingFirst] (the catalog's renaming state). */
@Suppress("LongParameterList") // As GroupHeading.
@Composable
internal fun GroupHeadingContent(
    name: String,
    isEditing: Boolean,
    onRename: (String) -> Unit,
    grip: GroupGripActions,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
    isRenamingFirst: Boolean = false,
) {
    var isRenaming by rememberSaveable { mutableStateOf(isRenamingFirst) }
    Row(
        modifier
            .fillMaxWidth()
            .padding(top = Spacing.sectionGap)
            .heightIn(min = Sizes.groupHeadingHeight),
        verticalAlignment = Alignment.Bottom,
    ) {
        val text = Modifier.weight(1f).padding(bottom = Spacing.headingToContent)
        if (isEditing && isRenaming) {
            NameField(
                name = name,
                onDone = { renamed ->
                    isRenaming = false
                    if (renamed != name) onRename(renamed)
                },
                modifier = text,
            )
        } else {
            HeadingName(
                name = name,
                isEditing = isEditing,
                onRename = { isRenaming = true },
                onMoveUp = onMoveUp,
                onMoveDown = onMoveDown,
                modifier = text,
            )
        }
        if (isEditing) {
            Box(
                Modifier
                    .size(TouchTargets.min)
                    .touchTargetOutline()
                    .groupGrip(onPickUp = grip.onPickUp, onMove = grip.onMove, onDrop = grip.onDrop),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    icon = R.drawable.icon_move,
                    size = scaledIconSize(IconSizes.card),
                    colour = AppTheme.palette.onSurface,
                    description = null,
                )
            }
        }
    }
}

// The name and, in edit mode, the rename mark; a heading node with the edit actions.
@Composable
private fun HeadingName(
    name: String,
    isEditing: Boolean,
    onRename: () -> Unit,
    onMoveUp: (() -> Unit)?,
    onMoveDown: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    val description = stringResource(R.string.edit_group_description, name)
    val actions =
        listOfNotNull(
            action(stringResource(R.string.edit_rename_action), onRename),
            onMoveUp?.let { action(stringResource(R.string.edit_move_up_action), it) },
            onMoveDown?.let { action(stringResource(R.string.edit_move_down_action), it) },
        )
    val semantics =
        if (isEditing) {
            Modifier
                .tappable(onTap = onRename, onTapLabel = null, onEdit = null)
                .clearAndSetSemantics {
                    heading()
                    contentDescription = description
                    customActions = actions
                }
        } else {
            Modifier.semantics { heading() }
        }
    Row(
        modifier.then(semantics),
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AppText(
            text = name,
            style = TextStyles.section,
            colour = palette.onSurfaceMuted,
            maxLines = 2,
            modifier = Modifier.weight(1f, fill = false),
        )
        if (isEditing) {
            Icon(
                icon = R.drawable.icon_rename,
                size = lineIconSize(IconSizes.inline, sectionSpec),
                colour = palette.onSurfaceMuted,
                description = null,
            )
        }
    }
}

// The name as a field, focused at once; it hands back what it holds when it loses focus or on Done.
@Composable
private fun NameField(name: String, onDone: (String) -> Unit, modifier: Modifier = Modifier) {
    val state = remember { TextFieldState(name) }
    var hadFocus by remember { mutableStateOf(false) }
    val done = { onDone(state.text.toString().trim()) }
    Field(
        state = state,
        placeholder = name,
        modifier =
        modifier.onFocusChanged { focus ->
            if (hadFocus && !focus.hasFocus) done()
            hadFocus = focus.hasFocus
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onImeAction = { done() },
        isFocusedFirst = true,
    )
}

private fun action(label: String, onAction: () -> Unit): CustomAccessibilityAction =
    CustomAccessibilityAction(label) {
        onAction()
        true
    }
