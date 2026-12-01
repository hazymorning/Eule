package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * How far a download has come (components 8.18): an 8 dp line, `onSurface` from the start over a
 * `surfaceField` track, growing over `Motion.stateChange`, and [text] under it ("4.2 of 18 MB").
 */
@Composable
internal fun ProgressLine(fraction: Float, text: String, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    val shown = remember { Animatable(fraction) }
    LaunchedEffect(fraction) { shown.animateTo(fraction, Motion.stateChange()) }
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Column(
        modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) { progressBarRangeInfo = ProgressBarRangeInfo(fraction, 0f..1f) },
        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.progressHeight)
                .drawBehind {
                    val radius = CornerRadius(size.height / 2)
                    drawRoundRect(color = palette.surfaceField, cornerRadius = radius)
                    val width = size.width * shown.value.coerceIn(minimumValue = 0f, maximumValue = 1f)
                    val start = if (isRtl) size.width - width else 0f
                    drawRoundRect(
                        color = palette.onSurface,
                        topLeft = Offset(x = start, y = 0f),
                        size = Size(width = width, height = size.height),
                        cornerRadius = radius,
                    )
                },
        )
        AppText(text = text, style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 2)
    }
}
