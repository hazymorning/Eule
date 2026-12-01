package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.LocalShowsTouchTargets
import io.github.hazymorning.zuhause.design.component.RoomLight
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.design.palette.Seeds

/**
 * A component's catalog entry: its states in pages of [perPage], so that a page at font scale 2
 * fits the render, each with its touch targets outlined.
 */
internal fun pagedEntry(name: String, states: List<LabelledState>, perPage: Int): CatalogEntry {
    val pages =
        states.chunked(perPage).mapIndexed { index, page ->
            "page${index + 1}" to @Composable { StateColumn(page) }
        }
    return CatalogEntry(name = name, states = pages.toMap())
}

@Composable
private fun StateColumn(states: List<LabelledState>) {
    CompositionLocalProvider(LocalShowsTouchTargets provides true) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            states.forEach { state ->
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                    Note(state.label, maxLines = 2)
                    state.content()
                }
            }
        }
    }
}

/** The window's width: the phone the page is rendered for. */
@Composable
internal fun windowWidth(): Dp {
    val width = LocalWindowInfo.current.containerSize.width
    return with(LocalDensity.current) { width.toDp() }
}

/** Spreads its content over the window's whole width, past the page's margins. */
@Composable
internal fun Modifier.fullBleed(): Modifier = requiredWidth(windowWidth())

/**
 * The page's backdrop as a room's own: an image prepared for a room at the phone's density, for a
 * window of the page's width at a phone's aspect, so a room card shows its sharp crop.
 */
@Composable
internal fun rememberRoomBackdrop(): Backdrop {
    val page = LocalPageBackdrop.current.backdrop
    val density = LocalDensity.current.density
    val width = windowWidth()
    return remember(page, width, density) {
        page.prepare(DpSize(width, width * PHONE_ASPECT), density, BackdropPlace.Room).backdrop
    }
}

/** The generated backdrop of hue slot [slot] (foundations 9.6.3), for a row of distinct rooms. */
internal fun generatedRoom(slot: Int): Backdrop {
    val hue = Seeds.generatedHues[slot % Seeds.generatedHues.size]
    return Backdrop.Generated(Seed(hue = hue, chroma = minOf(a = Seeds.generatedChroma, b = Seeds.chromaCap(hue))))
}

private const val PHONE_ASPECT = 2.2f

internal val lightsOff = RoomLight(on = 0, count = 3, canSetBrightness = true)
internal val oneLightOn = RoomLight(on = 1, count = 3, brightness = 75)
internal val allLightsOn = RoomLight(on = 3, count = 3, brightness = 100)
internal val singleLightOff = RoomLight(on = 0, count = 1)
internal val lightsUnavailable = RoomLight(on = 0, count = 3, isUnavailable = true)

internal const val ROOM_TEMPERATURE = 21.3
internal const val ONE_WORD_ROOM = "Bad"
