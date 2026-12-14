package io.github.hazymorning.malu.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.ui.theme.MaluTheme

/** The Malu mark in its own colors, in the version the logo has for the tones of the page it lies on. */
@Composable
fun BrandMark(height: Dp, modifier: Modifier = Modifier) {
    val mark = painterResource(if (MaluTheme.palette.isDark) R.drawable.brand_mark_on_dark else R.drawable.brand_mark_on_light)
    // The words next to it name Malu already.
    Image(mark, contentDescription = null, modifier = modifier.height(height).aspectRatio(mark.ratio))
}

/** The Malu mark in one color: the page's ink, made quieter, so that it belongs to whatever look a dashboard sets. */
@Composable
fun QuietBrandMark(height: Dp, modifier: Modifier = Modifier) {
    val mark = painterResource(R.drawable.brand_mark_mono)
    Image(
        mark,
        contentDescription = stringResource(R.string.app_name),
        colorFilter = ColorFilter.tint(MaluTheme.palette.ink.copy(alpha = QUIET)),
        modifier = modifier.height(height).aspectRatio(mark.ratio),
    )
}

private val Painter.ratio: Float get() = intrinsicSize.width / intrinsicSize.height

/** How much of the ink the quiet mark keeps. */
private const val QUIET = 0.32f
