package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes

/**
 * The pinned bar of a room, All rooms and Settings (screens 0.3), under the status bar: the back
 * button when there is somewhere to go back to ([onBack]; Home's own bar has none), then the
 * [connection] notice. While content scrolls under it ([isFilled]) it gets a `backdropTop` fill,
 * the status bar's strip included, and a hairline edge, fading in and out.
 */
@Composable
public fun TopBar(
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    connection: ConnectionNotice? = null,
    isFilled: Boolean = false,
) {
    val palette = AppTheme.palette
    val fill by animateFloatAsState(if (isFilled) 1f else 0f, Motion.fade(), label = "fill")
    val backing =
        Modifier.drawBehind {
            drawRect(palette.backdropTop.copy(alpha = fill))
            val edge = Strokes.hairline.toPx()
            drawLine(
                color = palette.hairline.copy(alpha = palette.hairline.alpha * fill),
                start = Offset(x = 0f, y = size.height - edge / 2),
                end = Offset(x = size.width, y = size.height - edge / 2),
                strokeWidth = edge,
            )
        }
    Row(
        modifier
            .fillMaxWidth()
            .then(backing)
            .windowInsetsPadding(WindowInsets.statusBars)
            .heightIn(min = Sizes.topBarHeight)
            .padding(
                start = if (onBack == null) Spacing.screenMargin else Spacing.screenMargin - Spacing.s2,
                end = Spacing.screenMargin,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBack != null) {
            IconButton(
                icon = R.drawable.icon_back,
                description = stringResource(R.string.app_back_description),
                onTap = onBack,
                hasDisc = true,
            )
        }
        if (connection != null) Notice(connection = connection)
    }
}
