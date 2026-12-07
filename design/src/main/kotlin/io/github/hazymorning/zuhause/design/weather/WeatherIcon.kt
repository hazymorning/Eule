package io.github.hazymorning.zuhause.design.weather

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

/**
 * A weather's [glyph] at [size] in [tint], alive: the glyph's own drawing, by the pen of every glyph
 * ([Sizes.glyphStroke]), each of its parts moving as that weather does, slowly and in a loop without a seam. The sun's
 * rays turn, the moon rocks, a cloud drifts, rain, hail and snow fall out of it, fog and wind draw past, and lightning
 * flickers. Only the drawing moves: nothing around it is laid out or composed again. Any other glyph stands still.
 */
@Composable
public fun WeatherIcon(glyph: Glyph, tint: Color, modifier: Modifier = Modifier, size: Dp = Sizes.forecastGlyph) {
    val vector = ImageVector.vectorResource(glyph.drawable)
    val parts = remember(vector) { vector.parts() }
    val loop by rememberInfiniteTransition(label = "weather").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(LOOP, easing = LinearEasing), RepeatMode.Restart),
        label = "loop",
    )
    Canvas(modifier = modifier.size(size)) {
        val grid = this.size.width / GRID
        val pen = Stroke(width = Sizes.glyphStroke.toPx() / grid, cap = StrokeCap.Round, join = StrokeJoin.Round)
        scale(scale = grid, pivot = Offset.Zero) {
            val scene = Scene(scope = this, parts = parts, tint = tint, pen = pen, loop = loop)
            when (glyph) {
                Glyph.WeatherSunny -> scene.sun()
                Glyph.WeatherClearNight -> scene.moon()
                Glyph.WeatherCloudy -> scene.cloud()
                Glyph.WeatherPartlyCloudy -> scene.sunBehindCloud()
                Glyph.WeatherPartlyCloudyNight -> scene.moonBehindCloud()
                Glyph.WeatherRainy -> scene.falling(turns = RAIN_TURNS, by = Offset(x = 0f, y = RAIN_FALL))
                Glyph.WeatherPouring -> scene.falling(turns = POUR_TURNS, by = Offset(x = -POUR_SLANT, y = RAIN_FALL))
                Glyph.WeatherHail -> scene.falling(turns = POUR_TURNS, by = Offset(x = 0f, y = RAIN_FALL))
                Glyph.WeatherSnowy -> scene.falling(turns = SNOW_TURNS, by = Offset(x = 0f, y = SNOW_FALL), sway = SNOW_SWAY)
                Glyph.WeatherLightning -> scene.lightning()
                Glyph.WeatherFog -> scene.fog()
                Glyph.WeatherWindy -> scene.wind()
                Glyph.WeatherExceptional -> scene.warning()
                else -> scene.still()
            }
        }
    }
}

// A glyph's parts on its grid, with what draws them and how far its loop has come (0 to 1).
private class Scene(
    private val scope: DrawScope,
    private val parts: List<Path>,
    private val tint: Color,
    private val pen: Stroke,
    private val loop: Float,
) {
    fun still() = draw(from = 0, until = parts.size)

    // The disc rests while the rays turn by one ray's place, so the loop ends as it began.
    fun sun() {
        draw(parts.first())
        scope.rotate(degrees = turn(SUN_TURNS) * RAY_STEP, pivot = CENTRE) { draw(from = 1, until = parts.size) }
    }

    fun moon() = scope.rotate(degrees = swing(MOON_TURNS) * MOON_ROCK, pivot = CENTRE) { draw(parts.first()) }

    fun cloud() = scope.translate(left = swing(CLOUD_TURNS) * CLOUD_DRIFT) { draw(parts.first()) }

    // The rays reach out and draw back one after the other, as the sun flickers behind a cloud that drifts.
    fun sunBehindCloud() {
        val rays = parts.size - 2
        for (index in 0 until rays) {
            val reach = swing(RAY_TURNS, offset = index.toFloat() / rays)
            scope.scale(scale = 1f + reach * RAY_REACH, pivot = CENTRE) {
                draw(parts[index], alpha = RAY_REST + (1f - RAY_REST) * abs(reach))
            }
        }
        draw(parts[rays])
        scope.translate(left = swing(CLOUD_TURNS) * CLOUD_DRIFT / 2) { draw(parts.last()) }
    }

    // The moon rocks about its own middle behind a cloud that drifts.
    fun moonBehindCloud() {
        val moon = parts.last()
        scope.rotate(degrees = swing(MOON_TURNS) * MOON_ROCK, pivot = moon.getBounds().center) { draw(moon) }
        scope.translate(left = swing(CLOUD_TURNS) * CLOUD_DRIFT / 2) { draw(parts.first()) }
    }

    // What falls out of the cloud falls one after the other, [by] this far each time, [turns] times in the loop: it
    // appears under the cloud, falls and fades before it starts anew. Snow sways a little on its way.
    fun falling(turns: Int, by: Offset, sway: Float = 0f) {
        draw(parts.first())
        val drops = parts.size - 1
        for (index in 0 until drops) {
            val fall = turn(turns, offset = index.toFloat() / drops)
            val aside = sway * sin(fall * 2 * PI.toFloat())
            scope.translate(left = by.x * (fall - REST) + aside, top = by.y * (fall - REST)) {
                draw(parts[index + 1], alpha = sin(fall * PI.toFloat()))
            }
        }
    }

    // The bolt strikes twice in quick succession and then stands, once in the loop's turn.
    fun lightning() {
        draw(parts.first())
        val strike = turn(BOLT_TURNS)
        val isDark = strike in BOLT_FIRST || strike in BOLT_SECOND
        draw(parts.last(), alpha = if (isDark) BOLT_DARK else 1f)
    }

    // The two banks of fog draw past each other under the cloud.
    fun fog() {
        draw(parts.first())
        for (index in 1 until parts.size) {
            val way = if (index % 2 == 0) 1f else -1f
            scope.translate(left = way * swing(FOG_TURNS) * FOG_DRIFT) { draw(parts[index]) }
        }
    }

    // Each gust blows a little ahead and falls back, the three one after the other.
    fun wind() {
        for (index in parts.indices) {
            val blow = swing(WIND_TURNS, offset = index.toFloat() / parts.size)
            scope.translate(left = blow * WIND_BLOW) { draw(parts[index]) }
        }
    }

    // The mark under the cloud dims and returns, as a warning light does.
    fun warning() {
        val glow = WARNING_REST + (1f - WARNING_REST) * abs(swing(WARNING_TURNS))
        for (index in 0 until parts.lastIndex) draw(parts[index], alpha = glow)
        draw(parts.last())
    }

    private fun draw(from: Int, until: Int) {
        for (index in from until until) draw(parts[index])
    }

    private fun draw(path: Path, alpha: Float = 1f) = scope.drawPath(path = path, color = tint, alpha = alpha, style = pen)

    // How far the [turns]th part of the loop has come, from 0 to 1, started [offset] of a turn in.
    private fun turn(turns: Int, offset: Float = 0f): Float = (loop * turns + offset).mod(1f)

    // A swing from -1 to 1 and back, [turns] times in the loop.
    private fun swing(turns: Int, offset: Float = 0f): Float = sin(turn(turns, offset) * 2 * PI.toFloat())
}

// The glyph's paths in the order it draws them; the weather glyphs have no groups that move them.
private fun ImageVector.parts(): List<Path> {
    val paths = mutableListOf<Path>()
    fun collect(group: VectorGroup) {
        group.forEach { node ->
            when (node) {
                is VectorGroup -> collect(node)
                is VectorPath -> paths += node.pathData.toPath()
            }
        }
    }
    collect(root)
    return paths
}

// The glyphs' grid, and its middle, where the sun and the moon stand.
private const val GRID = 24f
private val CENTRE = Offset(x = GRID / 2, y = GRID / 2)

// One loop of every weather, in milliseconds; each motion takes a whole number of turns in it, so none shows a seam.
private const val LOOP = 24_000

private const val SUN_TURNS = 3
private const val RAY_STEP = 45f
private const val MOON_TURNS = 4
private const val MOON_ROCK = 5f
private const val CLOUD_TURNS = 3
private const val CLOUD_DRIFT = 0.7f
private const val RAY_TURNS = 6
private const val RAY_REACH = 0.06f
private const val RAY_REST = 0.55f
private const val RAIN_TURNS = 14
private const val POUR_TURNS = 20
private const val SNOW_TURNS = 7
private const val RAIN_FALL = 2.4f
private const val POUR_SLANT = 1f
private const val SNOW_FALL = 2f
private const val SNOW_SWAY = 0.5f

// Where in its fall a drop stands as the glyph draws it: in the middle, so it starts above its place and ends below.
private const val REST = 0.5f
private const val BOLT_TURNS = 6
private val BOLT_FIRST = 0.02f..0.06f
private val BOLT_SECOND = 0.1f..0.13f
private const val BOLT_DARK = 0.25f
private const val FOG_TURNS = 4
private const val FOG_DRIFT = 0.9f
private const val WIND_TURNS = 8
private const val WIND_BLOW = 0.8f
private const val WARNING_TURNS = 6
private const val WARNING_REST = 0.4f
