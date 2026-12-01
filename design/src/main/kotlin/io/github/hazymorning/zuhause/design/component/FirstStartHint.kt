package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * The one line on Home after the first sign-in that teaches the long press into edit mode
 * (components 5.3). It takes no long press itself, so a long press on it reaches the screen and
 * opens edit mode: it shows what it says. [onDismiss] closes it for good. TalkBack reads its text,
 * offers "Edit" as its long click and "Dismiss" as an action.
 */
@Composable
public fun FirstStartHint(onDismiss: () -> Unit, onEdit: () -> Unit, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    val text = stringResource(R.string.home_hint)
    val editLabel = stringResource(R.string.edit_enter_action)
    val dismissLabel = stringResource(R.string.app_dismiss_action)
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = TouchTargets.min)
            .clip(RoundedCornerShape(Radii.card))
            .drawBehind { drawRect(palette.surface) }
            .clearAndSetSemantics {
                contentDescription = text
                onLongClick(label = editLabel) {
                    onEdit()
                    true
                }
                customActions =
                    listOf(
                        CustomAccessibilityAction(dismissLabel) {
                            onDismiss()
                            true
                        },
                    )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Row(
            Modifier
                .weight(1f)
                .padding(start = Spacing.s4, top = Spacing.s3, bottom = Spacing.s3),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                icon = R.drawable.icon_hint,
                size = scaledIconSize(IconSizes.card),
                colour = palette.onSurface,
                description = null,
            )
            AppText(text = text, style = TextStyles.body, colour = palette.onSurface, modifier = Modifier.weight(1f))
        }
        IconButtonFrame(
            icon = R.drawable.icon_close,
            iconSize = scaledIconSize(IconSizes.inline),
            colour = palette.onSurface,
            disc = null,
            description = dismissLabel,
            onTap = onDismiss,
            isEnabled = true,
            haptic = null,
        )
    }
}
