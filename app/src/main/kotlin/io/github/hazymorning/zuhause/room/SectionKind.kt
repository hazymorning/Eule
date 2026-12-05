package io.github.hazymorning.zuhause.room

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.R

/** The sections of a room in the reference's order; Other holds what none of them names. */
enum class SectionKind { Lighting, Media, ClimateAndShading, Scenes, SecurityAndSensors, Other }

/** The words a section of this kind is headed with. */
@get:StringRes
internal val SectionKind.title: Int
    get() =
        when (this) {
            SectionKind.Lighting -> R.string.room_section_lighting
            SectionKind.Media -> R.string.room_section_media
            SectionKind.ClimateAndShading -> R.string.room_section_climate
            SectionKind.Scenes -> R.string.room_section_scenes
            SectionKind.SecurityAndSensors -> R.string.room_section_security
            SectionKind.Other -> R.string.room_section_other
        }
