package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The details sheet of a camera (components 7.8): the [still] at full width in its own aspect ratio
 * (16:9 until one is loaded) and its time under it ("Still · 18:38", [stillTime]). The caller
 * refreshes it every `Timing.stillRefresh` while the sheet is open; a new still cross-fades in.
 * Without a still, a `surfaceField` panel with the camera icon stands in its place and the line says
 * "Refreshing"; while [isRefreshing] (the still is older than `Timing.stillStale` and a new one
 * loads) the line says so too. [isError]: the last still stays and an error line says why.
 */
@Composable
public fun CameraSheet(
    name: String,
    room: String?,
    still: ImageBitmap?,
    stillTime: String?,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
    isRefreshing: Boolean = false,
    isUnavailable: Boolean = false,
    hasBattery: Boolean = false,
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = R.drawable.icon_camera, name = name, subLine = room)
        if (isUnavailable) {
            UnavailableText(hasBattery = hasBattery)
        } else {
            Still(still = still)
            StillLine(
                stillTime = stillTime.takeIf { still != null },
                isRefreshing = !isError && (isRefreshing || still == null),
            )
            if (isError) ErrorLine(text = stringResource(R.string.sheet_camera_error))
        }
    }
}

// The still at full width in its own aspect ratio, a new one cross-fading in.
@Composable
private fun Still(still: ImageBitmap?) {
    val palette = AppTheme.palette
    val ratio = still?.let { it.width.toFloat() / it.height } ?: WIDE_RATIO
    Crossfade(targetState = still, animationSpec = Motion.backdropCrossfade(), label = "still") { shown ->
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(ratio)
                .clip(RoundedCornerShape(Radii.artLarge))
                .drawBehind { drawRect(palette.surfaceField) },
            contentAlignment = Alignment.Center,
        ) {
            if (shown == null) {
                Icon(
                    icon = R.drawable.icon_camera,
                    size = scaledIconSize(IconSizes.large),
                    colour = palette.onSurfaceMuted,
                    description = null,
                )
            } else {
                Image(
                    bitmap = shown,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

// "Still · 18:38", or the pending ring and "Refreshing" while a new still loads.
@Composable
private fun StillLine(stillTime: String?, isRefreshing: Boolean) {
    val muted = AppTheme.palette.onSurfaceMuted
    val line =
        when {
            isRefreshing -> stringResource(R.string.card_camera_refreshing)
            stillTime != null -> stringResource(R.string.card_camera_still, stillTime)
            else -> return
        }
    Row(
        Modifier.padding(top = Spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (isRefreshing) PendingRing(colour = { muted })
        AppText(text = line, style = TextStyles.support, colour = muted, maxLines = 2)
    }
}

private const val WIDE_RATIO = 16f / 9f
