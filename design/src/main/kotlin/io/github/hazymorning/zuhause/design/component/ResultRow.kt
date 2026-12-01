package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A control found in Add card (components 8.16): its icon in a disc (dropped from
 * `TextStyles.scaleOneColumn`), its name over [lead] and [value] as a lead and value ("Kitchen ·
 * Off", "Not shown automatically · Power"), and Add at the end (under the text where its word does
 * not fit beside it), or a muted "Added" once
 * the control has a visible card in the target. Add plays `Haptics.undo`.
 */
@Composable
internal fun ResultRow(
    @DrawableRes icon: Int,
    name: String,
    lead: String,
    value: String,
    isAdded: Boolean,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
    hasDivider: Boolean = false,
) {
    val palette = AppTheme.palette
    TextAndButton(
        gap = Spacing.s4,
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.rowHeight)
            .topDivider(isShown = hasDivider, colour = palette.hairline)
            .padding(vertical = Spacing.s2),
        first = { ResultText(icon = icon, name = name, lead = lead, value = value) },
        second = { AddButton(isAdded = isAdded, onAdd = onAdd) },
    )
}

// The control's icon in a disc, its name over the sub-line; one node for TalkBack.
@Composable
private fun ResultText(@DrawableRes icon: Int, name: String, lead: String, value: String) {
    val palette = AppTheme.palette
    Row(
        Modifier.semantics(mergeDescendants = true) {},
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (TextStyles.fontScale < TextStyles.scaleOneColumn) IconDisc(icon = icon)
        Column(Modifier.weight(1f)) {
            AppText(text = name, style = TextStyles.strong, colour = palette.onSurface, maxLines = 2)
            LeadAndValue(lead = lead, value = value, style = TextStyles.support, colour = { palette.onSurfaceMuted })
        }
    }
}

// Add, or a muted "Added" that cannot be tapped.
@Composable
private fun AddButton(isAdded: Boolean, onAdd: () -> Unit) {
    val palette = AppTheme.palette
    ButtonFrame(
        text = stringResource(if (isAdded) R.string.edit_added else R.string.edit_add),
        icon = if (isAdded) R.drawable.icon_check else R.drawable.icon_add,
        roles =
        ButtonRoles(
            fill = palette.surfaceField,
            pressedFill = palette.surfacePressed,
            content = if (isAdded) palette.onSurfaceMuted else palette.onSurface,
        ),
        onTap = onAdd,
        isLarge = false,
        isEnabled = !isAdded,
        isPending = false,
        haptic = Haptics.undo,
        sidePadding = Spacing.s4,
        contentAlignment = Alignment.CenterHorizontally,
        dimsWhenDisabled = false,
    )
}
