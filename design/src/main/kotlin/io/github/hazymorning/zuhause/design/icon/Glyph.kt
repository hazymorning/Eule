package io.github.hazymorning.zuhause.design.icon

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorNode
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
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
    Music(R.drawable.glyph_music),
    Lights(R.drawable.glyph_lights),
    Link(R.drawable.glyph_link),
    Edit(R.drawable.glyph_edit),
    Undo(R.drawable.glyph_undo),
    Grip(R.drawable.glyph_grip),
    Image(R.drawable.glyph_image),
    Search(R.drawable.glyph_search),
    Grid(R.drawable.glyph_grid),
    Row(R.drawable.glyph_row),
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

/** [glyph]'s drawing as it is drawn at [size]: on its own grid, its strokes as wide there as [Sizes.glyphStroke]. */
@Composable
internal fun glyphVector(glyph: Glyph, size: Dp): ImageVector {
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
