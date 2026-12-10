package io.github.hazymorning.zuhause.design.icon

import android.graphics.Matrix
import android.graphics.RectF
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.layout.layout
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Sizes

/** The outline icons: Lucide's shapes on a 24 grid, drawn by one pen ([Sizes.glyphStroke]) at every size. */
public enum class Glyph(@param:DrawableRes internal val drawable: Int) {
    Back(R.drawable.glyph_back),
    Close(R.drawable.glyph_close),
    ChevronRight(R.drawable.glyph_chevron_right),
    ChevronLeft(R.drawable.glyph_chevron_left),
    ChevronUp(R.drawable.glyph_chevron_up),
    ChevronDown(R.drawable.glyph_chevron_down),
    Settings(R.drawable.glyph_settings),
    Play(R.drawable.glyph_play),
    Pause(R.drawable.glyph_pause),
    Stop(R.drawable.glyph_stop),
    Next(R.drawable.glyph_next),
    Previous(R.drawable.glyph_previous),
    Volume(R.drawable.glyph_volume),
    VolumeOff(R.drawable.glyph_volume_off),
    Power(R.drawable.glyph_power),
    Check(R.drawable.glyph_check),
    Star(R.drawable.glyph_star),
    Plus(R.drawable.glyph_plus),
    Minus(R.drawable.glyph_minus),
    ArrowDown(R.drawable.glyph_arrow_down),
    ArrowUp(R.drawable.glyph_arrow_up),
    Warning(R.drawable.glyph_warning),
    Offline(R.drawable.glyph_offline),
    Retry(R.drawable.glyph_retry),
    Home(R.drawable.glyph_home),
    Room(R.drawable.glyph_room),
    Music(R.drawable.glyph_music),
    Lights(R.drawable.glyph_lights),
    Link(R.drawable.glyph_link),
    Details(R.drawable.glyph_details),
    Edit(R.drawable.glyph_edit),
    Undo(R.drawable.glyph_undo),
    Grip(R.drawable.glyph_grip),
    Image(R.drawable.glyph_image),
    Search(R.drawable.glyph_search),
    LightFloor(R.drawable.glyph_light_floor),
    Outlet(R.drawable.glyph_outlet),
    Heating(R.drawable.glyph_heating),
    Thermostat(R.drawable.glyph_thermostat),
    Blind(R.drawable.glyph_blind),
    Garage(R.drawable.glyph_garage),
    Speaker(R.drawable.glyph_speaker),
    Tv(R.drawable.glyph_tv),
    Remote(R.drawable.glyph_remote),
    Receiver(R.drawable.glyph_receiver),
    Scene(R.drawable.glyph_scene),
    Humidity(R.drawable.glyph_humidity),
    Air(R.drawable.glyph_air),
    Energy(R.drawable.glyph_energy),
    Illuminance(R.drawable.glyph_illuminance),
    Sensor(R.drawable.glyph_sensor),
    DoorOpen(R.drawable.glyph_door_open),
    DoorClosed(R.drawable.glyph_door_closed),
    Window(R.drawable.glyph_window),
    Motion(R.drawable.glyph_motion),
    Leak(R.drawable.glyph_leak),
    Smoke(R.drawable.glyph_smoke),
    LockClosed(R.drawable.glyph_lock_closed),
    LockOpen(R.drawable.glyph_lock_open),
    Camera(R.drawable.glyph_camera),
    Vacuum(R.drawable.glyph_vacuum),
    Dock(R.drawable.glyph_dock),
    Locate(R.drawable.glyph_locate),
    Spot(R.drawable.glyph_spot),
    Presence(R.drawable.glyph_presence),
    Generic(R.drawable.glyph_generic),
    Bed(R.drawable.glyph_bed),
    Kitchen(R.drawable.glyph_kitchen),
    Dining(R.drawable.glyph_dining),
    Bath(R.drawable.glyph_bath),
    Toilet(R.drawable.glyph_toilet),
    Office(R.drawable.glyph_office),
    Toys(R.drawable.glyph_toys),
    Car(R.drawable.glyph_car),
    Garden(R.drawable.glyph_garden),
    Storage(R.drawable.glyph_storage),
    Washer(R.drawable.glyph_washer),
    Gym(R.drawable.glyph_gym),
    Workshop(R.drawable.glyph_workshop),
    Library(R.drawable.glyph_library),
    Closet(R.drawable.glyph_closet),
    Pool(R.drawable.glyph_pool),
    WeatherSunny(R.drawable.glyph_weather_sunny),
    WeatherClearNight(R.drawable.glyph_weather_clear_night),
    WeatherCloudy(R.drawable.glyph_weather_cloudy),
    WeatherPartlyCloudy(R.drawable.glyph_weather_partly_cloudy),
    WeatherFog(R.drawable.glyph_weather_fog),
    WeatherHail(R.drawable.glyph_weather_hail),
    WeatherLightning(R.drawable.glyph_weather_lightning),
    WeatherPouring(R.drawable.glyph_weather_pouring),
    WeatherRainy(R.drawable.glyph_weather_rainy),
    WeatherSnowy(R.drawable.glyph_weather_snowy),
    WeatherWindy(R.drawable.glyph_weather_windy),
    WeatherExceptional(R.drawable.glyph_weather_exceptional),
}

/**
 * Draws [glyph] at [size] in [tint], its strokes [Sizes.glyphStroke] wide whatever the size, so that the glyphs of a
 * screen have one weight. [description] names it for TalkBack when no text beside it does; a glyph inside a named
 * control passes null.
 */
@Composable
public fun GlyphIcon(
    glyph: Glyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.icon,
    description: String? = null,
) {
    Image(
        painter = rememberVectorPainter(glyphVector(glyph, size)),
        contentDescription = description,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}

/**
 * [glyph] at the end of a row or a line, such as a chevron or a check: drawn as [GlyphIcon] draws it, laid out as wide
 * as its ink ([inkWide]), so that its ink, not its box, ends on the line the words above it end on.
 */
@Composable
public fun EndGlyph(
    glyph: Glyph,
    tint: Color,
    modifier: Modifier = Modifier,
    size: Dp = Sizes.iconSmall,
    description: String? = null,
) {
    GlyphIcon(
        glyph = glyph,
        tint = tint,
        modifier = modifier.inkWide(glyph = glyph, size = size),
        size = size,
        description = description,
    )
}

/**
 * Lays out what holds [glyph] at [size], its [GlyphIcon] or a box as large around it, as wide as the glyph's ink and no
 * wider, the ink filling that width, and as tall as before, so that a row centres it as it did. Glyphs leave their
 * grid's edges free unevenly, a chevron nearly a third of it and a check a tenth: at a row's end their boxes would each
 * stop short of the line the row's words end on by a gap of their own, and stand off those words by more than the
 * row's gap.
 */
@Composable
public fun Modifier.inkWide(glyph: Glyph, size: Dp = Sizes.iconSmall): Modifier {
    val ink = glyphInk(glyph, size)
    return layout { measurable, constraints ->
        val box = measurable.measure(constraints.copy(minWidth = 0, maxWidth = Constraints.Infinity))
        val start = ink.left.roundToPx()
        layout(width = (ink.right - ink.left).roundToPx(), height = box.height) { box.place(x = -start, y = 0) }
    }
}

/**
 * What [glyph] draws in its box of [size], to the edge of its ink: its paths with their strokes [Sizes.glyphStroke]
 * wide and round at their ends and corners, as Lucide's pen draws them. Glyphs fill their grid unevenly, a remote
 * narrow and a star to its edges, so what keeps to a glyph, as a tab's badge does, keeps to this, not to the box.
 */
@Composable
internal fun glyphInk(glyph: Glyph, size: Dp): DpRect {
    val drawn = ImageVector.vectorResource(glyph.drawable)
    return remember(drawn, size) { drawn.ink(size) }
}

// The ink of the vector drawn at [size]: the bounds of its paths, as their groups move them, each stroke's half a pen's
// width further, in dp from the box's top start corner.
private fun ImageVector.ink(size: Dp): DpRect {
    val pen = Sizes.glyphStroke.value * viewportWidth / size.value
    val ink = RectF(Float.MAX_VALUE, Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE)
    fun add(node: VectorNode, matrix: Matrix) {
        when (node) {
            is VectorGroup -> {
                val inner =
                    Matrix(matrix).apply {
                        preTranslate(node.translationX + node.pivotX, node.translationY + node.pivotY)
                        preRotate(node.rotation)
                        preScale(node.scaleX, node.scaleY)
                        preTranslate(-node.pivotX, -node.pivotY)
                    }
                node.forEach { add(it, inner) }
            }

            is VectorPath -> {
                // The path as points no further than a hundredth of the grid from it, so its curves count as drawn
                // rather than by their control points.
                val traced = node.pathData.toPath().asAndroidPath().approximate(TRACE)
                val points = FloatArray(traced.size / 3 * 2) { traced[it / 2 * 3 + 1 + it % 2] }
                matrix.mapPoints(points)
                val reach = if (node.stroke == null) 0f else matrix.mapRadius(pen / 2)
                for (at in points.indices step 2) {
                    ink.union(points[at] - reach, points[at + 1] - reach, points[at] + reach, points[at + 1] + reach)
                }
            }
        }
    }
    root.forEach { add(it, Matrix()) }
    val across = size.value / viewportWidth
    val down = size.value / viewportHeight
    return DpRect(
        left = (ink.left * across).dp,
        top = (ink.top * down).dp,
        right = (ink.right * across).dp,
        bottom = (ink.bottom * down).dp,
    )
}

// How close the points that trace a glyph's path lie to it, in its grid.
private const val TRACE = 0.01f

// [glyph]'s drawing as it is drawn at [size]: on its own grid, its strokes as wide there as [Sizes.glyphStroke].
@Composable
private fun glyphVector(glyph: Glyph, size: Dp): ImageVector {
    val drawn = ImageVector.vectorResource(glyph.drawable)
    return remember(drawn, size) { drawn.stroked(width = Sizes.glyphStroke.value * drawn.viewportWidth / size.value) }
}

// The vector with each of its strokes [width] wide, in its viewport's units.
private fun ImageVector.stroked(width: Float): ImageVector =
    ImageVector
        .Builder(
            name = name,
            defaultWidth = defaultWidth,
            defaultHeight = defaultHeight,
            viewportWidth = viewportWidth,
            viewportHeight = viewportHeight,
            tintColor = tintColor,
            tintBlendMode = tintBlendMode,
            autoMirror = autoMirror,
        ).apply { root.forEach { add(it, width) } }
        .build()

private fun ImageVector.Builder.add(node: VectorNode, width: Float) {
    when (node) {
        is VectorGroup -> {
            addGroup(
                name = node.name,
                rotate = node.rotation,
                pivotX = node.pivotX,
                pivotY = node.pivotY,
                scaleX = node.scaleX,
                scaleY = node.scaleY,
                translationX = node.translationX,
                translationY = node.translationY,
                clipPathData = node.clipPathData,
            )
            node.forEach { add(it, width) }
            clearGroup()
        }

        is VectorPath -> {
            addPath(
                pathData = node.pathData,
                pathFillType = node.pathFillType,
                name = node.name,
                fill = node.fill,
                fillAlpha = node.fillAlpha,
                stroke = node.stroke,
                strokeAlpha = node.strokeAlpha,
                strokeLineWidth = if (node.stroke == null) node.strokeLineWidth else width,
                strokeLineCap = node.strokeLineCap,
                strokeLineJoin = node.strokeLineJoin,
                strokeLineMiter = node.strokeLineMiter,
                trimPathStart = node.trimPathStart,
                trimPathEnd = node.trimPathEnd,
                trimPathOffset = node.trimPathOffset,
            )
        }
    }
}
