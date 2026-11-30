package io.github.hazymorning.zuhause

/* reason */ val c1 = Color.Red
val u2 = "https://example.org"; val c2 = Color.Blue
val c3 = AppTheme.palette.onSurface.copy(alpha = 0.5f)
val c4 = AppTheme.palette.onSurface.copy(0.5f)
val c5 = AppTheme.palette.onSurface.copy(red = 1f, alpha = drag)
val d6 = with(density) { 12.toDp() }
val d7 = with(density) { 14f.toSp() }
val d8 = with(density) { size.toDpSize() }
val m9 = Modifier.offset { IntOffset(0, 12) }
val m10 = Modifier.offset { IntOffset(x = drag.roundToInt(), y = 12) }
val s11 = IntSize(48, 48)
val m12 = Modifier.graphicsLayer { translationX = 12f }
val m13 = Modifier.graphicsLayer(translationY = -8f)
val m14 = Modifier.drawBehind { translate(left = 12f, top = 0f) { drawRect(color) } }
val o15 = Offset(4f, 0f)
val s16 = Size(24f, 24f)
fun p17() = placeable.placeRelative(x = 16, y = 0)
val b18 = Brush.verticalGradient(0.4f to palette.surface, 1f to palette.onSurface)
val b19 = Brush.verticalGradient(listOf(palette.surface, palette.onSurface), startY = 120f)
val b20 = Brush.horizontalGradient(
    0.2f to palette.surface,
    1f to palette.onSurface,
)
val g23 = android.graphics.LinearGradient(0f, 0f, 0f, 120f, start, end, Shader.TileMode.CLAMP)
val r24 = RoundedCornerShape(12)
val k25 = Stroke(width = 2f)
fun l26() = drawLine(color, start, end, strokeWidth = 2f)
val e27 = Modifier.graphicsLayer { shadowElevation = 8f }
val f28 = BlurEffect(16f, 16f)
val k29 = 12.dp
val t30 = TextStyle(fontSize = 14.sp)
/* a */ val t31 = TextStyle.Default /* b */
/*
 * block comment
 */ val c34 = Color.Green
val s35 = "/* not a comment */"; val c35 = Color.Black
val q36 = '"'; val c36 = Color.White
val r37 = """raw // text"""; val c37 = Color.Gray
val c38 = Color.Magenta // reason
val e39 = "escaped \" // quote"; val c39 = Color.Cyan
