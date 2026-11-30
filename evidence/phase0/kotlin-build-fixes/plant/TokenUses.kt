package io.github.hazymorning.zuhause

// Color.Red in a line comment, and 12.dp too
/* Color(0xFF000000) in a block comment */
/**
 * KDoc: TextStyle.Default, IntOffset(0, 12), copy(alpha = 0.5f)
 */
val surface = AppTheme.palette.surface
val faded = AppTheme.palette.onSurface.copy(alpha = scrimAlpha)
val hidden = AppTheme.palette.onSurface.copy(alpha = 0f)
val counted = state.copy(useCount = state.useCount + 1)
val dragged = Modifier.offset { IntOffset(x = drag.roundToInt(), y = 0) }
val slid = Modifier.offset { IntOffset(dragX.roundToInt(), 0) }
val none = IntSize.Zero
val centre = Offset(size.width / 2, size.height / 2)
val moved = Modifier.drawBehind { translate(left = offset.x) { drawRect(color) } }
val layer = Modifier.graphicsLayer { translationX = drag }
val px = with(density) { Spacing.card.toPx() }
val backdrop = Brush.verticalGradient(listOf(palette.surface, palette.onSurface))
val shape = RoundedCornerShape(Radius.card)
val style = TextStyles.body
val address = "http://homeassistant.local:8123" // and a comment with Color.Red
val span = style.toSpanStyle()
val animated = animateColorAsState(palette.surface)
fun `server's name is shown`() = Unit
