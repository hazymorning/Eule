package x

import androidx.compose.ui.graphics.lerp

private const val CORNER_PERCENT = 25
private const val PEEK_FRACTION = 0.85f

@Composable
fun RoomPeek(name: String, palette: Palette) {
    val a = palette.onSurface.copy(alpha = .4f)
    val b = lerp(start = palette.surface, stop = palette.onSurface, fraction = 0.12f)
    val c = colorResource(android.R.color.white)
    val d = colorResource(R.color.room_accent)
    val e = RoundedCornerShape(percent = CORNER_PERCENT)
    val f = Modifier.fillMaxWidth(fraction = PEEK_FRACTION)
    val g = Modifier.aspectRatio(ratio = 1.6f)
    val h = constraints.copy(maxHeight = 300)
    val i = layout(width = placeable.width, height = 300) {}
    val j = drawCircle(color = scrim, radius = 24f)
    val k = CornerRadius(x = 12f, y = 12f)
    val l = TextStyles.body.copy(shadow = Shadow(color = scrim, blurRadius = 8f))
    val m = Modifier.alpha(alpha = 0.6f)
    BasicText(text = name)
    val n = Offset(24.toFloat(), 0f)
    val o = size.copy(height = 120f)
    val p = drawCircle(palette.onSurface, 24f)
    val q = palette.onSurface.copy(.5f)
    val r = WindowInsets(left = 48, right = 48)
    val s = Constraints.fixed(width = 400, height = 300)
    val t = TextStyles.body.copy(textDecoration = underline)
    val u = TextStyles.body.merge(other)
    val v = BasicText(text = name, fontSynthesis = FontSynthesis.None)
    val w = Modifier.graphicsLayer(scaleX = 1.25f, scaleY = 1.25f)
    val x = 0xFF
    val y = 1_000
    val z = 1e3f
    val aa = palette.accent.compositeOver(palette.surface)
    val bb = Brush.verticalGradient(listOf(palette.surface, palette.scrim))
    val cc = dimensionResource(R.dimen.gap)
    val dd = BasicTextField(state = field, modifier = Modifier.semantics { contentDescription = styleDescription })
    val ee = 0..2
    val ff = "#FF0000".toColorInt()
}
