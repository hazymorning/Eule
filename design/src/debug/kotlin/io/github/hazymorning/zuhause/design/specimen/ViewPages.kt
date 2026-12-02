package io.github.hazymorning.zuhause.design.specimen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.card.SourceCard
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.ChipTone
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.SliderRow
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaCard
import io.github.hazymorning.zuhause.design.media.PlayPause
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.remote.DpadCard
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.settings.WarningButton
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.state.StatusNote
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised

// A raised card around the remote's status and playback rows.
private val panel = Modifier.padding(horizontal = Spacing.card, vertical = Spacing.grid)

/** Remote (light-phone3). */
@Composable
internal fun ColumnScope.RemotePage() {
    val colours = Zuhause.colours
    val type = Zuhause.type
    ScreenHeader(title = "Fernbedienung", subtitle = "LG OLED TV · Wohnzimmer", onBack = {})
    Body {
        Row(
            modifier = Modifier.raised(RoundedCornerShape(Radii.card)).then(panel),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = "LG OLED TV", style = type.name, colour = colours.ink)
                Text(text = "Apple TV · 28 %", style = type.status, colour = colours.accent)
            }
            RoundButton(
                glyph = Glyph.VolumeOff,
                description = "Stumm",
                onTap = {},
                tone = RoundTone.Off,
                size = Sizes.transport,
            )
            RoundButton(
                glyph = Glyph.Power,
                description = "Ausschalten",
                onTap = {},
                tone = RoundTone.Soft,
                size = Sizes.transport,
            )
        }
        DpadCard(onKey = {})
        SliderRow(
            level = level(start = 0.28f),
            description = "Lautstärke",
            isProtected = true,
            content = { PlayPause(isPlaying = true, onPlayPause = {}) },
            modifier = Modifier.raised(RoundedCornerShape(Radii.card)).then(panel),
        )
        Grid(
            { SourceCard(name = "Apple TV", isSelected = true, onTap = {}, modifier = it) },
            { SourceCard(name = "Live TV", isSelected = false, onTap = {}, modifier = it) },
        )
    }
}

/** Music with the speaker group (light-phone4). */
@Composable
internal fun ColumnScope.MusicPage() {
    ScreenHeader(title = "Musik", subtitle = "1 Lautsprecher spielt", onBack = {})
    Body {
        MediaCard(source = "Wohnzimmer +1", title = "Autumn Leaves", isPlaying = true, onPlayPause = {}, onTap = {})
        Section {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SectionHeader(title = "Lautsprecher-Gruppe", modifier = Modifier.weight(1f))
                Chip(text = "Alle", onTap = {})
            }
            val first = level(start = 0.38f)
            val second = level(start = 0.30f)
            val third = level(start = 0.2f)
            SettingsGroup(
                rows =
                listOf(
                    { SpeakerRow(name = "Sonos Wohnzimmer", isGrouped = true, onToggle = {}, volume = first) },
                    { SpeakerRow(name = "Küche Lautsprecher", isGrouped = true, onToggle = {}, volume = second) },
                    { SpeakerRow(name = "Schlafzimmer Speaker", isGrouped = false, onToggle = {}, volume = third) },
                ),
            )
        }
    }
}

/** Lights by room (light-phone5). */
@Composable
internal fun ColumnScope.LightsPage() {
    ScreenHeader(
        title = "Licht",
        subtitle = "3 von 12 Lichtern an",
        onBack = {},
        content = { Chip(text = "Alle aus", onTap = {}, tone = ChipTone.Solid) },
    )
    Body {
        Section {
            SectionHeader(title = "Wohnzimmer", action = "Alle aus")
            Grid(
                { LightCard(name = "Stehlampe", status = "72 %", isOn = true, modifier = it) },
                { LightCard(name = "Esstisch", status = "55 %", isOn = true, modifier = it) },
            )
        }
        Section {
            SectionHeader(title = "Küche", action = "Alle an", isActionMuted = true)
            Grid(
                { LightCard(name = "Arbeitsplatte", status = "Aus", isOn = false, modifier = it) },
                { LightCard(name = "Deckenlicht", status = "Aus", isOn = false, modifier = it) },
            )
        }
    }
}

@Composable
private fun LightCard(name: String, status: String, isOn: Boolean, modifier: Modifier) {
    DeviceCard(
        glyph = Glyph.Lights,
        name = name,
        status = status,
        look = if (isOn) CardLook.Active else CardLook.Inactive,
        action = CardAction.Tap(Glyph.Power, if (isOn) "Ausschalten" else "Einschalten") {},
        onTap = {},
        modifier = modifier,
    )
}

/** Settings (light-phone6), with the connection note and an empty state below. */
@Composable
internal fun ColumnScope.SettingsPage() {
    ScreenHeader(title = "Einstellungen", onBack = {})
    Body {
        Section {
            SectionHeader(title = "Verbindung")
            SettingsGroup(
                rows =
                listOf(
                    { SettingsRow(label = "Zuhause", value = "Haus Berger", isStrong = true) },
                    { SettingsRow(label = "Verbindung", value = "Lokal verbunden", isStrong = true) },
                    { SettingsRow(label = "Server", value = "homeassistant.local") },
                ),
            )
        }
        Section {
            SectionHeader(title = "App")
            SettingsGroup(
                rows =
                listOf(
                    { SettingsRow(label = "Version", value = "Kamea 0.1.0") },
                    { SettingsRow(label = "Update", content = { Chip(text = "Prüfen", onTap = {}) }) },
                ),
            )
        }
        WarningButton(text = "Abmelden", onTap = {})
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            StatusNote(text = "Verbindung getrennt · verbinde neu")
        }
        MessageState(
            glyph = Glyph.Star,
            title = "Noch keine Favoriten",
            message = "Tippe in einer Detailansicht auf den Stern, um ein Gerät hier abzulegen.",
        )
        MessageState(
            glyph = Glyph.Offline,
            title = "Zuhause nicht erreichbar",
            message = "Der Server antwortet nicht. Die App versucht es weiter.",
            action = "Erneut versuchen",
            isError = true,
        )
    }
}
