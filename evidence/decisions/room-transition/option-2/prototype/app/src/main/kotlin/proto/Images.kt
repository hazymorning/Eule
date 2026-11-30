package proto

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/** Stand-ins for a room's sharp and soft backdrop images: own drawings, no photos. */
class Images {
    private val sharp = HashMap<Int, ImageBitmap>()
    private val soft = HashMap<Int, ImageBitmap>()

    fun sharp(room: Int): ImageBitmap = sharp.getOrPut(room) { draw(room, soft = false) }

    fun soft(room: Int): ImageBitmap = soft.getOrPut(room) { draw(room, soft = true) }

    private fun draw(room: Int, soft: Boolean): ImageBitmap {
        val width = if (soft) 60 else 600
        val height = if (soft) 120 else 800
        val image = ImageBitmap(width, height)
        val hues = listOf(Color(0xFF7A9E7E), Color(0xFFB98B5E), Color(0xFF6C8EB0))
        val base = hues[(room - 1) % hues.size]
        CanvasDrawScope().draw(Density(1f), LayoutDirection.Ltr, Canvas(image), Size(width.toFloat(), height.toFloat())) {
            drawRect(Brush.verticalGradient(listOf(base, Color(0xFF1E2A33))))
            if (!soft) {
                for (i in 0 until 9) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.10f + 0.05f * (i % 3)),
                        radius = 40f + 30f * i,
                        center = Offset(width * 0.65f, height * 0.35f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 6f),
                    )
                }
                drawRect(Color(0xFF263238), topLeft = Offset(0f, height * 0.78f), size = Size(width.toFloat(), height * 0.22f))
            }
        }
        return image
    }
}
