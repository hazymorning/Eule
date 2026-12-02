package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.NowPlayingBar
import io.github.hazymorning.zuhause.design.navigation.BottomNavigation
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.room.RoomCard
import io.github.hazymorning.zuhause.design.room.RoomLight
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.weather.WeatherCard

/** Home as the reference draws it (light-phone1), with the floating player over the navigation. */
@Composable
internal fun ColumnScope.HomePage(photo: ImageBitmap?) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Body {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.buttons)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(text = "Hallo", style = type.greeting, colour = colours.ink, modifier = Modifier.weight(1f))
                RoundButton(
                    glyph = Glyph.Settings,
                    description = "Einstellungen",
                    onTap = {},
                    tone = RoundTone.Muted,
                    size = Sizes.header,
                )
            }
            Text(
                text = "Um 18:30 Abendessen mit Anna · 3 Lichter sind an.",
                style = type.briefing,
                colour = colours.inkMuted,
                modifier = Modifier.widthIn(max = Sizes.weatherBriefing),
            )
        }
        WeatherCard(
            temperature = "14,2°",
            glyph = Glyph.WeatherPartlyCloudy,
            condition = "Teils bewölkt · Gefühlt 13°",
            low = "9°",
            high = "17°",
            onTap = {},
        )
        Section {
            SectionHeader(title = "Favoriten")
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.LightFloor,
                        name = "Stehlampe",
                        status = "72 %",
                        look = CardLook.Active,
                        action = CardAction.Tap(Glyph.Power, "Ausschalten") {},
                        onTap = {},
                        isCompact = true,
                        modifier = modifier,
                    )
                },
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.Scene,
                        name = "Filmabend",
                        status = "Warmes Licht",
                        look = CardLook.Inactive,
                        action = CardAction.Tap(Glyph.Play, "Starten") {},
                        onTap = {},
                        isCompact = true,
                        modifier = modifier,
                    )
                },
            )
        }
        RoomCards(photo)
    }
    Column(modifier = Modifier.padding(horizontal = Spacing.page).padding(bottom = Spacing.floatingGap)) {
        NowPlayingBar(
            title = "Autumn Leaves",
            detail = "Sonos Wohnzimmer +1 · Bill Evans Trio",
            isPlaying = true,
            onPlayPause = {},
            onHide = {},
            onTap = {},
        )
    }
    BottomNavigation(selected = Tab.Home, onSelect = {})
}

/** The rooms carousel: a picture, the worst picture for white text, and a tone. */
@Composable
internal fun RoomCards(photo: ImageBitmap?) {
    val width =
        with(LocalDensity.current) {
            LocalWindowInfo.current.containerSize.width
                .toDp()
        } *
            Sizes.roomCardWidth
    Section {
        SectionHeader(title = "Räume", action = "Alle Räume")
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
        ) {
            RoomCard(
                name = "Wohnzimmer",
                summary = "21,2 °C · 2 Lichter an",
                tone = RoomTone.WarmSand,
                picture = photo ?: warmRoom(),
                light = RoomLight(isOn = true, description = "Licht im Wohnzimmer", onToggle = {}),
                onTap = {},
                modifier = Modifier.width(width),
            )
            RoomCard(
                name = "Küche",
                summary = "22,0 °C · Lichter aus",
                tone = RoomTone.OatLimewash,
                picture = whiteRoom(),
                light = RoomLight(isOn = false, description = "Licht in der Küche", onToggle = {}),
                onTap = {},
                modifier = Modifier.width(width),
            )
            RoomCard(
                name = "Schlafzimmer",
                summary = "19,5 °C · Lichter aus",
                tone = RoomTone.MistSlate,
                light = RoomLight(isOn = false, description = "Licht im Schlafzimmer", onToggle = {}),
                onTap = {},
                modifier = Modifier.width(width),
            )
        }
    }
}
