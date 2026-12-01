package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.palette.Palette

/**
 * The backdrops every component is shown on (foundations 15). The images are drawn here in code so
 * that no photo enters the repository. Until the palette algorithm exists, every generated backdrop
 * is the placeholder palette's wash and looks the same.
 */
public enum class CatalogBackdrop {
    GeneratedSage,
    GeneratedSlate,
    GeneratedRose,
    GeneratedClay,
    GeneratedNeutral,
    ImageBright,
    ImageDark,
    ImageSaturated,
    ;

    public val key: String get() = name.replaceFirstChar(Char::lowercase)

    public fun draw(scope: DrawScope, palette: Palette) {
        when (this) {
            GeneratedSage, GeneratedSlate, GeneratedRose, GeneratedClay, GeneratedNeutral -> {
                scope.drawRect(Brush.verticalGradient(listOf(palette.backdropTop, palette.backdropBottom)))
            }

            ImageBright -> {
                scope.drawImageBright()
            }

            ImageDark -> {
                scope.drawImageDark()
            }

            ImageSaturated -> {
                scope.drawImageSaturated()
            }
        }
    }
}

private val brightTop = Color(0xFFF4F1EA)
private val brightBottom = Color(0xFFC9B79C)
private val brightBand = Color(0xFFFFFFFF)
private const val BRIGHT_BAND_START = 0.30f
private const val BRIGHT_BAND_END = 0.45f
private val darkTop = Color(0xFF1B1A18)
private val darkBottom = Color(0xFF3A3530)
private val darkGrid = Color(0xFFFFFFFF)
private val darkGridPitch = 64.dp
private val darkGridLine = 1.dp
private val saturatedTopStart = Color(0xFFD9442B)
private val saturatedTopEnd = Color(0xFF2F7D4F)
private val saturatedBottomStart = Color(0xFF2B5DA8)
private val saturatedBottomEnd = Color(0xFFE8C547)

internal fun DrawScope.drawImageBright() {
    drawRect(Brush.verticalGradient(listOf(brightTop, brightBottom)))
    drawRect(
        brightBand,
        topLeft = Offset(x = 0f, y = size.height * BRIGHT_BAND_START),
        size = Size(width = size.width, height = size.height * (BRIGHT_BAND_END - BRIGHT_BAND_START)),
    )
}

internal fun DrawScope.drawImageDark() {
    drawRect(Brush.verticalGradient(listOf(darkTop, darkBottom)))
    val pitch = darkGridPitch.toPx()
    val line = darkGridLine.toPx()
    generateSequence(pitch) { it + pitch }.takeWhile { it < size.width }.forEach { x ->
        drawRect(darkGrid, topLeft = Offset(x = x, y = 0f), size = Size(width = line, height = size.height))
    }
    generateSequence(pitch) { it + pitch }.takeWhile { it < size.height }.forEach { y ->
        drawRect(darkGrid, topLeft = Offset(x = 0f, y = y), size = Size(width = size.width, height = line))
    }
}

internal fun DrawScope.drawImageSaturated() {
    val quadrant = Size(width = size.width / 2, height = size.height / 2)
    drawRect(saturatedTopStart, topLeft = Offset.Zero, size = quadrant)
    drawRect(saturatedTopEnd, topLeft = Offset(x = quadrant.width, y = 0f), size = quadrant)
    drawRect(saturatedBottomStart, topLeft = Offset(x = 0f, y = quadrant.height), size = quadrant)
    drawRect(saturatedBottomEnd, topLeft = Offset(x = quadrant.width, y = quadrant.height), size = quadrant)
}
