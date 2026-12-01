package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.design.R

/**
 * The spoken name of a card icon (`edit_icon_<name>`), for "Automatic: floor lamp" and TalkBack in
 * the icon choice. Icons that differ only by state share a name (door, lock).
 */
@StringRes
internal fun iconName(@DrawableRes icon: Int): Int = iconNames.getValue(icon)

private val iconNames: Map<Int, Int> =
    mapOf(
        R.drawable.icon_light_ceiling to R.string.edit_icon_light_ceiling,
        R.drawable.icon_light_floor to R.string.edit_icon_light_floor,
        R.drawable.icon_light_desk to R.string.edit_icon_light_desk,
        R.drawable.icon_light_table to R.string.edit_icon_light_table,
        R.drawable.icon_light_wall to R.string.edit_icon_light_wall,
        R.drawable.icon_light_bulb to R.string.edit_icon_light_bulb,
        R.drawable.icon_light_strip to R.string.edit_icon_light_strip,
        R.drawable.icon_outlet to R.string.edit_icon_outlet,
        R.drawable.icon_switch to R.string.edit_icon_switch,
        R.drawable.icon_heating to R.string.edit_icon_heating,
        R.drawable.icon_thermostat to R.string.edit_icon_thermostat,
        R.drawable.icon_cooling to R.string.edit_icon_cooling,
        R.drawable.icon_fan to R.string.edit_icon_fan,
        R.drawable.icon_blind to R.string.edit_icon_blind,
        R.drawable.icon_curtain to R.string.edit_icon_curtain,
        R.drawable.icon_garage to R.string.edit_icon_garage,
        R.drawable.icon_gate to R.string.edit_icon_gate,
        R.drawable.icon_speaker to R.string.edit_icon_speaker,
        R.drawable.icon_tv to R.string.edit_icon_tv,
        R.drawable.icon_receiver to R.string.edit_icon_receiver,
        R.drawable.icon_scene to R.string.edit_icon_scene,
        R.drawable.icon_scene_movie to R.string.edit_icon_scene_movie,
        R.drawable.icon_scene_night to R.string.edit_icon_scene_night,
        R.drawable.icon_scene_morning to R.string.edit_icon_scene_morning,
        R.drawable.icon_scene_evening to R.string.edit_icon_scene_evening,
        R.drawable.icon_scene_dinner to R.string.edit_icon_scene_dinner,
        R.drawable.icon_scene_relax to R.string.edit_icon_scene_relax,
        R.drawable.icon_scene_reading to R.string.edit_icon_scene_reading,
        R.drawable.icon_scene_music to R.string.edit_icon_scene_music,
        R.drawable.icon_scene_off to R.string.edit_icon_scene_off,
        R.drawable.icon_scene_leave to R.string.edit_icon_scene_leave,
        R.drawable.icon_scene_arrive to R.string.edit_icon_scene_arrive,
        R.drawable.icon_scene_bath to R.string.edit_icon_scene_bath,
        R.drawable.icon_scene_coffee to R.string.edit_icon_scene_coffee,
        R.drawable.icon_scene_sleep to R.string.edit_icon_scene_sleep,
        R.drawable.icon_humidity to R.string.edit_icon_humidity,
        R.drawable.icon_air to R.string.edit_icon_air,
        R.drawable.icon_power to R.string.edit_icon_power,
        R.drawable.icon_battery to R.string.edit_icon_battery,
        R.drawable.icon_illuminance to R.string.edit_icon_illuminance,
        R.drawable.icon_sensor to R.string.edit_icon_sensor,
        R.drawable.icon_door_open to R.string.edit_icon_door,
        R.drawable.icon_door_closed to R.string.edit_icon_door,
        R.drawable.icon_window to R.string.edit_icon_window,
        R.drawable.icon_motion to R.string.edit_icon_motion,
        R.drawable.icon_leak to R.string.edit_icon_leak,
        R.drawable.icon_smoke to R.string.edit_icon_smoke,
        R.drawable.icon_detector to R.string.edit_icon_detector,
        R.drawable.icon_lock_closed to R.string.edit_icon_lock,
        R.drawable.icon_lock_open to R.string.edit_icon_lock,
        R.drawable.icon_camera to R.string.edit_icon_camera,
        R.drawable.icon_generic to R.string.edit_icon_generic,
    )
