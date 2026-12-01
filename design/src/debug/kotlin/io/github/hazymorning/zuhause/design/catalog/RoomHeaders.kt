package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.component.RoomHeader
import io.github.hazymorning.zuhause.design.component.RoomLightBar
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace

internal val roomHeader =
    pagedEntry(
        name = "roomHeader",
        states =
        listOf(
            LabelledState("with lights") { Header(name = ROOM, humidity = HUMIDITY, hasLights = true) },
            LabelledState(
                "no lights, temperature only",
            ) { Header(name = "Hallway", humidity = null, hasLights = false) },
            LabelledState("42 characters") { Header(name = LONG_NAME_GERMAN, humidity = HUMIDITY, hasLights = true) },
            LabelledState("40 characters, no meta") {
                Header(name = LONG_NAME_ENGLISH, humidity = null, temperature = null, hasLights = false)
            },
        ),
        perPage = 2,
    )

/** [content] across the window in a room's palette over its backdrop: the page's, as a room's. */
@Composable
internal fun InRoom(content: @Composable (hasImage: Boolean) -> Unit) {
    val backdrop = rememberRoomBackdrop()
    AppTheme(backdrop = backdrop) {
        Box(Modifier.fullBleed()) {
            BackdropView(backdrop, BackdropPlace.Room, Modifier.matchParentSize())
            Column { content(backdrop is BackdropImage) }
        }
    }
}

@Composable
private fun Header(name: String, humidity: Int?, hasLights: Boolean, temperature: Double? = ROOM_TEMPERATURE) {
    InRoom { hasImage ->
        Spacer(Modifier.height(Sizes.topBarHeight))
        RoomHeader(
            name = name,
            temperature = temperature,
            humidity = humidity,
            hasImage = hasImage,
            content =
            if (hasLights) {
                {
                    RoomLightBar(
                        light = oneLightOn,
                        onToggle = {},
                        onBrightnessChange = {},
                        onBrightnessChangeFinished = {},
                        onEdit = {},
                    )
                }
            } else {
                null
            },
        )
        Spacer(Modifier.height(Sizes.cardHeightSmall))
    }
}

private const val HUMIDITY = 46
