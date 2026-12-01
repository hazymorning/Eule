package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.round
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.RoomCardForeground
import io.github.hazymorning.zuhause.design.component.RoomHeader
import io.github.hazymorning.zuhause.design.component.RoomLightBar
import io.github.hazymorning.zuhause.design.component.TopBar
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage

/**
 * The room under its top bar during the transition (foundations 12.4.3): header, room-light bar and
 * a group of cards, fading in over `Motion.roomContentFade` and rising by `Motion.roomContentRise`.
 * While the name and the room light travel ([isTravelling]), the header's own stay hidden and only
 * say where they are at rest.
 */
@Composable
internal fun TransitionRoomContent(
    name: String,
    backdrop: Backdrop,
    progress: Float,
    places: StillPlaces,
    isTravelling: Boolean,
) {
    val content = Motion.roomContentFade.valueAt(progress)
    val rise = with(LocalDensity.current) { (Motion.roomContentRise * (1 - content)).toPx() }
    // While the name and the room light travel, the header's own are hidden and say where they rest.
    val nameModifier =
        if (isTravelling) {
            Modifier.alpha(0f).onPlaced { places.headerName = places.atRest(it, rise) }
        } else {
            Modifier
        }
    val barModifier =
        if (isTravelling) {
            Modifier.alpha(0f).onPlaced { places.bar = places.atRest(it, rise) }
        } else {
            Modifier
        }
    Column(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                alpha = content
                translationY = rise
            },
    ) {
        TopBar(onBack = {})
        RoomHeader(
            name = name,
            temperature = ROOM_TEMPERATURE,
            humidity = HUMIDITY,
            hasImage = backdrop is BackdropImage,
            nameModifier = nameModifier,
            onNameLayout = { places.headerLines = it },
        ) {
            RoomLightBar(
                light = oneLightOn,
                onToggle = {},
                onBrightnessChange = {},
                onBrightnessChangeFinished = {},
                onEdit = null,
                modifier = barModifier,
            )
        }
        Row(
            Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.sectionGap),
            horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap),
        ) {
            Box(Modifier.weight(1f)) { SmallLight(name = "Ceiling", isOn = true) }
            Box(Modifier.weight(1f)) { SmallLight(name = "Floor lamp", isOn = false) }
        }
    }
}

@Composable
private fun SmallLight(name: String, isOn: Boolean) {
    LightCard(
        name = name,
        icon = R.drawable.icon_light_ceiling,
        size = CardSize.Small,
        isOn = isOn,
        brightness = BRIGHTNESS,
        hasDetails = true,
        onToggle = {},
        onBrightnessChange = {},
        onBrightnessChangeFinished = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = null,
    )
}

/** A copy of the card's meta at the card's place, laid out as the card lays it out, fading out. */
@Composable
internal fun CardForeground(frame: StillFrame, cardSize: DpSize, isOnImage: Boolean) {
    Box(
        Modifier
            .offset { frame.card.topLeft.round() }
            .size(cardSize)
            .padding(start = Spacing.s6, end = Spacing.s5, bottom = Spacing.s5)
            .alpha(1 - Motion.roomCardForegroundFade.valueAt(frame.progress)),
    ) {
        RoomCardForeground(
            temperature = ROOM_TEMPERATURE,
            light = oneLightOn,
            isOnImage = isOnImage,
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
        )
    }
}

private const val HUMIDITY = 46
private const val BRIGHTNESS = 75
