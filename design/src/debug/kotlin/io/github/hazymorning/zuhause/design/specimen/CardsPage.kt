package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardControl
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaCard
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.weather.WeatherCard

/** The reference's card anatomy and states (light-stage1), plus pending and error. */
@Composable
internal fun ColumnScope.CardsPage(photo: ImageBitmap?) {
    Body {
        Section {
            SectionHeader(title = "Karten und Zustände")
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.LightFloor,
                        name = "Stehlampe Sofa",
                        status = "72 %",
                        look = CardLook.Active,
                        action = CardAction.Tap(Glyph.Power, SWITCH_OFF) {},
                        onTap = {},
                        control = CardControl.Brightness(level(start = 0.72f), isShown = true),
                        modifier = modifier,
                    )
                },
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.Heating,
                        name = "Fußbodenheizung",
                        status = "21,2 °C",
                        look = CardLook.Active,
                        action = CardAction.Details,
                        onTap = {},
                        control =
                        CardControl.Target(
                            value = "21,5°",
                            onLower = {},
                            onRaise = {},
                            canLower = true,
                            canRaise = true,
                        ),
                        modifier = modifier,
                    )
                },
            )
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.SceneMovie,
                        name = "Filmabend",
                        status = "Lampen dimmen · Rollladen zu",
                        look = CardLook.Inactive,
                        action = CardAction.Tap(Glyph.Play, START) {},
                        onTap = {},
                        modifier = modifier,
                    )
                },
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.Blind,
                        name = "Rollladen Wohnzimmer",
                        status = "Geschlossen",
                        look = CardLook.Inactive,
                        action = CardAction.Details,
                        onTap = {},
                        control = CardControl.Travel(onOpen = {}, onStop = {}, onClose = {}),
                        modifier = modifier,
                    )
                },
            )
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.LockOpen,
                        name = "Haustür-Schloss",
                        status = "Geöffnet",
                        look = CardLook.Warning,
                        action = CardAction.Hold(Glyph.LockOpen, "Zum Verriegeln halten") {},
                        onTap = {},
                        modifier = modifier,
                    )
                },
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.Outlet,
                        name = "Garten-Steckdose",
                        status = "Nicht erreichbar",
                        look = CardLook.Offline,
                        action = CardAction.Tap(Glyph.Power, SWITCH_ON) {},
                        onTap = {},
                        modifier = modifier,
                    )
                },
            )
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.LightCeiling,
                        name = "Deckenlicht",
                        status = "Wird eingeschaltet",
                        look = CardLook.Active,
                        action = CardAction.Tap(Glyph.Power, SWITCH_OFF) {},
                        onTap = {},
                        isPending = true,
                        modifier = modifier,
                    )
                },
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.LightDesk,
                        name = "Leselampe",
                        status = "Aus",
                        look = CardLook.Inactive,
                        action = CardAction.Tap(Glyph.Power, SWITCH_ON) {},
                        onTap = {},
                        error = "Lampe hat nicht reagiert",
                        modifier = modifier,
                    )
                },
            )
            Grid(
                { modifier ->
                    DeviceCard(
                        glyph = Glyph.LightFloor,
                        name = "Stehlampe",
                        status = "72 %",
                        look = CardLook.Active,
                        action = CardAction.Tap(Glyph.Power, SWITCH_OFF) {},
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
                        action = CardAction.Tap(Glyph.Play, START) {},
                        onTap = {},
                        isCompact = true,
                        modifier = modifier,
                    )
                },
            )
        }
        MediaCard(
            source = "Sonos Wohnzimmer +1 · Wiedergabe",
            title = "Autumn Leaves",
            detail = "Bill Evans Trio · Spotify",
            isPlaying = true,
            onPlayPause = {},
            onNext = {},
            onTap = {},
            volume = level(start = 0.38f),
        )
        WeatherCard(
            temperature = "14,2°",
            glyph = Glyph.WeatherPartlyCloudy,
            condition = "Teils bewölkt · Gefühlt 13°",
            low = "9°",
            high = "17°",
            onTap = {},
        )
        RoomCards(photo)
    }
}

/** A level that the specimen's sliders really move. */
@Composable
internal fun level(start: Float): CardLevel {
    var value by remember { mutableFloatStateOf(start) }
    return CardLevel(
        value = value,
        valueText = "${(value * PERCENT).toInt()} %",
        onChange = { value = it },
        onChangeFinished = {},
    )
}

private const val PERCENT = 100

private const val SWITCH_OFF = "Ausschalten"
private const val SWITCH_ON = "Einschalten"
private const val START = "Starten"
