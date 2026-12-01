package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

// Images drawn here, so that no photo enters the repository.

/** A card image: a lamp's shade against a wall. */
@Composable
internal fun sampleImage(): ImageBitmap =
    remember {
        drawnImage(width = IMAGE_SIZE, height = IMAGE_SIZE) {
            drawRect(Brush.verticalGradient(listOf(wallTop, wallBottom)))
            drawCircle(
                shade,
                radius = size.minDimension * SHADE_RADIUS,
                center = center.copy(y = size.height * SHADE_CENTRE),
            )
        }
    }

/** Album art: two fields of colour. */
@Composable
internal fun sampleArt(): ImageBitmap =
    remember {
        drawnImage(width = IMAGE_SIZE, height = IMAGE_SIZE) {
            drawRect(artTop)
            drawRect(
                artBottom,
                topLeft = Offset(x = 0f, y = size.height * ART_SPLIT),
                size = Size(width = size.width, height = size.height * (1 - ART_SPLIT)),
            )
        }
    }

/** A camera still: a doorway in daylight, with a bright sky at the top. */
@Composable
internal fun sampleStill(): ImageBitmap =
    remember {
        drawnImage(width = STILL_WIDTH, height = STILL_HEIGHT) {
            drawRect(Brush.verticalGradient(listOf(sky, garden, path)))
            drawRect(
                door,
                topLeft = Offset(x = size.width * DOOR_LEFT, y = size.height * DOOR_TOP),
                size = Size(width = size.width * DOOR_WIDTH, height = size.height * (1 - DOOR_TOP)),
            )
        }
    }

private fun drawnImage(width: Int, height: Int, draw: DrawScope.() -> Unit): ImageBitmap {
    val bitmap = ImageBitmap(width = width, height = height)
    CanvasDrawScope().draw(
        density = Density(1f),
        layoutDirection = LayoutDirection.Ltr,
        canvas = Canvas(bitmap),
        size = Size(width = width.toFloat(), height = height.toFloat()),
        block = draw,
    )
    return bitmap
}

private const val IMAGE_SIZE = 256
private const val STILL_WIDTH = 640
private const val STILL_HEIGHT = 360
private const val SHADE_RADIUS = 0.28f
private const val SHADE_CENTRE = 0.42f
private const val ART_SPLIT = 0.62f
private const val DOOR_LEFT = 0.38f
private const val DOOR_TOP = 0.30f
private const val DOOR_WIDTH = 0.24f
private val wallTop = Color(0xFF8A6F55)
private val wallBottom = Color(0xFF3E3229)
private val shade = Color(0xFFF2D7A6)
private val artTop = Color(0xFF2E4057)
private val artBottom = Color(0xFFD9A441)
private val sky = Color(0xFFDCE6EE)
private val garden = Color(0xFF9DA7A0)
private val path = Color(0xFF5B5E55)
private val door = Color(0xFF6B4A35)
