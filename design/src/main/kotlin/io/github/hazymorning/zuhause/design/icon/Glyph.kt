package io.github.hazymorning.zuhause.design.icon

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Sizes

/** The outline icons: Lucide's shapes at the reference's stroke of 1.6 on a 24 grid. */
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
    Grid(R.drawable.glyph_grid),
    Home(R.drawable.glyph_home),
    Music(R.drawable.glyph_music),
    Remote(R.drawable.glyph_remote),
    Lights(R.drawable.glyph_lights),
    Undo(R.drawable.glyph_undo),
    Grip(R.drawable.glyph_grip),
    Image(R.drawable.glyph_image),
    Search(R.drawable.glyph_search),
    Hidden(R.drawable.glyph_hidden),
    LightCeiling(R.drawable.glyph_light_ceiling),
    LightFloor(R.drawable.glyph_light_floor),
    LightDesk(R.drawable.glyph_light_desk),
    LightTable(R.drawable.glyph_light_table),
    LightWall(R.drawable.glyph_light_wall),
    LightStrip(R.drawable.glyph_light_strip),
    Outlet(R.drawable.glyph_outlet),
    Switch(R.drawable.glyph_switch),
    Heating(R.drawable.glyph_heating),
    Heater(R.drawable.glyph_heater),
    Thermostat(R.drawable.glyph_thermostat),
    Cooling(R.drawable.glyph_cooling),
    Fan(R.drawable.glyph_fan),
    AirPurifier(R.drawable.glyph_air_purifier),
    Blind(R.drawable.glyph_blind),
    Curtain(R.drawable.glyph_curtain),
    Garage(R.drawable.glyph_garage),
    Gate(R.drawable.glyph_gate),
    Speaker(R.drawable.glyph_speaker),
    Tv(R.drawable.glyph_tv),
    Receiver(R.drawable.glyph_receiver),
    Scene(R.drawable.glyph_scene),
    Humidity(R.drawable.glyph_humidity),
    Air(R.drawable.glyph_air),
    Energy(R.drawable.glyph_energy),
    Battery(R.drawable.glyph_battery),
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
    Washer(R.drawable.glyph_washer),
    Presence(R.drawable.glyph_presence),
    Calendar(R.drawable.glyph_calendar),
    Generic(R.drawable.glyph_generic),
    SceneMovie(R.drawable.glyph_scene_movie),
    SceneNight(R.drawable.glyph_scene_night),
    SceneMorning(R.drawable.glyph_scene_morning),
    SceneEvening(R.drawable.glyph_scene_evening),
    SceneDinner(R.drawable.glyph_scene_dinner),
    SceneRelax(R.drawable.glyph_scene_relax),
    SceneReading(R.drawable.glyph_scene_reading),
    SceneSleep(R.drawable.glyph_scene_sleep),
    SceneCoffee(R.drawable.glyph_scene_coffee),
    SceneBath(R.drawable.glyph_scene_bath),
    SceneLeave(R.drawable.glyph_scene_leave),
    SceneArrive(R.drawable.glyph_scene_arrive),
    WeatherSunny(R.drawable.glyph_weather_sunny),
    WeatherClearNight(R.drawable.glyph_weather_clear_night),
    WeatherCloudy(R.drawable.glyph_weather_cloudy),
    WeatherPartlyCloudy(R.drawable.glyph_weather_partly_cloudy),
    WeatherPartlyCloudyNight(R.drawable.glyph_weather_partly_cloudy_night),
    WeatherFog(R.drawable.glyph_weather_fog),
    WeatherHail(R.drawable.glyph_weather_hail),
    WeatherLightning(R.drawable.glyph_weather_lightning),
    WeatherPouring(R.drawable.glyph_weather_pouring),
    WeatherRainy(R.drawable.glyph_weather_rainy),
    WeatherDrizzle(R.drawable.glyph_weather_drizzle),
    WeatherSnowy(R.drawable.glyph_weather_snowy),
    WeatherWindy(R.drawable.glyph_weather_windy),
    WeatherExceptional(R.drawable.glyph_weather_exceptional),
}

/**
 * Draws [glyph] at [size] in [tint]. [description] names it for TalkBack when no text beside it
 * does; a glyph inside a named control passes null.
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
        painter = painterResource(glyph.drawable),
        contentDescription = description,
        modifier = modifier.size(size),
        colorFilter = ColorFilter.tint(tint),
    )
}
