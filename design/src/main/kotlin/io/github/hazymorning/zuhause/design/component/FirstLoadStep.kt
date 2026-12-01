package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets
import io.github.hazymorning.zuhause.design.bodySpec

/**
 * One step of Connect's first load (components 8.21): a slot for a check, then [text] in `body`, up
 * to two lines, at least a touch target high so the steps keep their places. The current step
 * ([isCurrent]) is in `onSurface`; a done step ([isDone], which wins) is muted with a check faded in
 * over `Motion.fade`; a coming step is muted. TalkBack reads a done step as "Reading rooms, done";
 * the current step is a polite live region, so its change is announced.
 */
@Composable
public fun FirstLoadStep(text: String, isDone: Boolean, isCurrent: Boolean, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    val isShownCurrent = isCurrent && !isDone
    val colour = if (isShownCurrent) palette.onSurface else palette.onSurfaceMuted
    val description = if (isDone) stringResource(R.string.connect_step_done_description, text) else text
    val slot = lineIconSize(IconSizes.inline, bodySpec)
    val check by animateFloatAsState(
        targetValue = if (isDone) 1f else 0f,
        animationSpec = Motion.fade(),
        label = "check",
    )
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = TouchTargets.min)
            .clearAndSetSemantics {
                contentDescription = description
                if (isShownCurrent) liveRegion = LiveRegionMode.Polite
            },
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(slot).graphicsLayer { alpha = check }) {
            if (check > 0f) {
                Icon(icon = R.drawable.icon_check, size = slot, colour = palette.onSurfaceMuted, description = null)
            }
        }
        AppText(text = text, style = TextStyles.body, colour = colour, maxLines = 2)
    }
}
