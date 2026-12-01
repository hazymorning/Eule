package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The top row in edit mode (components 8.19). On Home (no [onBack]) it takes the greeting's place:
 * "Edit Home", then Undo and Done. In a room and in All rooms it is the top bar: back, then Undo and
 * Done at the end. Undo is dimmed while [canUndo] is false and plays `Haptics.undo`.
 */
@Composable
public fun EditHeader(
    canUndo: Boolean,
    onUndo: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
) {
    val palette = AppTheme.palette
    Row(
        modifier
            .fillMaxWidth()
            .then(if (onBack == null) Modifier.padding(top = Spacing.s3) else Modifier)
            .heightIn(min = if (onBack == null) Sizes.buttonHeightLarge else Sizes.topBarHeight),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack == null) {
            AppText(
                text = stringResource(R.string.edit_home_heading),
                style = TextStyles.headingS,
                colour = palette.onSurface,
                maxLines = 2,
                modifier = Modifier.weight(1f).semantics { heading() },
            )
        } else {
            IconButton(
                icon = R.drawable.icon_back,
                description = stringResource(R.string.app_back_description),
                onTap = onBack,
                hasDisc = true,
            )
            Spacer(Modifier.weight(1f))
        }
        IconButton(
            icon = R.drawable.icon_undo,
            description = stringResource(R.string.edit_undo),
            onTap = onUndo,
            isEnabled = canUndo,
            haptic = Haptics.undo,
        )
        MainButton(text = stringResource(R.string.edit_done), onTap = onDone)
    }
}
