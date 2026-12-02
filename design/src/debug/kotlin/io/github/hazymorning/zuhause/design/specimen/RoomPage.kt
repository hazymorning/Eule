package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaCard
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.room.RoomLightCard
import io.github.hazymorning.zuhause.design.theme.RoomTone

/** A room as the reference draws it (light-phone2). */
@Composable
internal fun ColumnScope.RoomPage(photo: ImageBitmap?) {
    RoomHero(
        name = "Wohnzimmer",
        tone = RoomTone.WarmSand,
        picture = photo ?: warmRoom(),
        floor = "Erdgeschoss",
        climate = "21,2 °C · 48 % · 2 Lichter an",
        onBack = {},
    )
    Body {
        RoomLightCard(count = "2 Lichter an", isAnyOn = true, onAllOff = {}, level = level(start = 0.68f))
        Section {
            SectionHeader(title = "Medien & Lautsprecher")
            MediaCard(
                source = "Sonos Wohnzimmer · Wiedergabe",
                title = "Autumn Leaves",
                isPlaying = true,
                onPlayPause = {},
                onTap = {},
                volume = level(start = 0.38f),
            )
        }
        Section {
            SectionHeader(title = "Klima und Beschattung")
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.Blind,
                        name = "Rollladen",
                        status = "Geschlossen",
                        look = CardLook.Inactive,
                        action = CardAction.Details,
                        onTap = {},
                        modifier = modifier,
                    )
                },
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.Heating,
                        name = "Heizung",
                        status = "21,5 °C",
                        look = CardLook.Active,
                        action = CardAction.Details,
                        onTap = {},
                        modifier = modifier,
                    )
                },
            )
        }
    }
    RoomHero(name = "Bad", tone = RoomTone.BirchSage, floor = "Obergeschoss", climate = "23,0 °C · 61 %", onBack = {})
}
