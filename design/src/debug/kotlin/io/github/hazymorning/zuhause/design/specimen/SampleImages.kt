package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

// Pictures drawn here, so that no photo enters the repository.

/** The reference's warm room stand-in: a wall in evening light. */
@Composable
internal fun warmRoom(): ImageBitmap = remember { gradientImage(listOf(warmLight, warmMiddle, warmDark)) }

/** The worst picture for white text: almost white everywhere. */
@Composable
internal fun whiteRoom(): ImageBitmap = remember { gradientImage(listOf(Color.White, paper, Color.White)) }

private fun gradientImage(colours: List<Color>): ImageBitmap {
    val image = ImageBitmap(width = IMAGE_WIDTH, height = IMAGE_HEIGHT)
    CanvasDrawScope().draw(
        density = Density(density = 1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(image),
        size = Size(width = IMAGE_WIDTH.toFloat(), height = IMAGE_HEIGHT.toFloat()),
    ) {
        drawRect(
            Brush.linearGradient(
                colours,
                start = Offset.Zero,
                end = Offset(x = size.width, y = size.height),
            ),
        )
    }
    return image
}

private val warmLight = Color(0xFFB7A790)
private val warmMiddle = Color(0xFF6F6252)
private val warmDark = Color(0xFF373028)
private val paper = Color(0xFFF6F4F0)

private const val IMAGE_WIDTH = 480
private const val IMAGE_HEIGHT = 360
