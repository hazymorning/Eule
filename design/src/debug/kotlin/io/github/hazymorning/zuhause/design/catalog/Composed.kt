package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.ClimateActivity
import io.github.hazymorning.zuhause.design.component.ClimateCard
import io.github.hazymorning.zuhause.design.component.CoverCard
import io.github.hazymorning.zuhause.design.component.FirstStartHint
import io.github.hazymorning.zuhause.design.component.GroupHeading
import io.github.hazymorning.zuhause.design.component.HomeEmpty
import io.github.hazymorning.zuhause.design.component.HomeHeader
import io.github.hazymorning.zuhause.design.component.HomeWeather
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.RoomCard
import io.github.hazymorning.zuhause.design.component.RoomHeader
import io.github.hazymorning.zuhause.design.component.RoomLightBar
import io.github.hazymorning.zuhause.design.component.RoomRow
import io.github.hazymorning.zuhause.design.component.SceneCard
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.SensorCard
import io.github.hazymorning.zuhause.design.component.SwitchCard
import io.github.hazymorning.zuhause.design.component.TimeOfDay
import io.github.hazymorning.zuhause.design.component.TopBar

/** Home put together from fixtures as screens 1.1 orders it, to judge the whole layout. */
internal val homeComposed =
    CatalogEntry(
        name = "homeComposed",
        states =
        mapOf(
            "full" to @Composable { ComposedHome(rooms = sampleRooms.size, isFirstStart = true) },
            "small" to @Composable { ComposedHome(rooms = 1, favourites = 1, hasWeather = false) },
            "empty" to @Composable { EmptyHome() },
        ),
    )

/** A room put together from fixtures as screens 3.1 orders it, with its groups. */
internal val roomComposed =
    CatalogEntry(
        name = "roomComposed",
        states =
        mapOf(
            "grouped" to @Composable { ComposedRoom(isGrouped = true) },
            "calm" to @Composable { ComposedRoom(isGrouped = false) },
        ),
    )

@Composable
private fun ComposedHome(
    rooms: Int,
    isFirstStart: Boolean = false,
    favourites: Int = Counts.favouriteSlots,
    hasWeather: Boolean = true,
) {
    val first = rememberRoomBackdrop()
    Column(Modifier.fullBleed()) {
        HomeHeader(
            timeOfDay = TimeOfDay.Evening,
            statusParts = homeParts.takeIf { rooms > 1 }.orEmpty(),
            onOpenStatus = {},
            onEdit = {},
        )
        Column(Modifier.padding(horizontal = Spacing.screenMargin)) {
            if (isFirstStart) {
                Spacer(Modifier.height(Spacing.s2))
                FirstStartHint(onDismiss = {}, onEdit = {})
            }
            Spacer(Modifier.height(Spacing.s3))
            SectionHeading(text = "Favourites")
            CardGrid(favouriteCards.take(favourites).map { CardSize.Small to it })
            if (hasWeather) {
                Spacer(Modifier.height(Spacing.blockGap))
                SampleWeather()
            }
            Spacer(Modifier.height(Spacing.s3))
            RoomsHeading(hasAllRooms = rooms >= Counts.allRoomsFrom)
        }
        RoomRow(rooms = List(rooms) { it }, key = { it }) { index ->
            RoomCard(
                name = sampleRooms[index],
                backdrop = if (index == 0) first else generatedRoom(index),
                temperature = ROOM_TEMPERATURE - index,
                light = if (index % 2 == 0) oneLightOn else lightsOff,
                onOpen = {},
                onToggleLight = {},
                onEdit = {},
            )
        }
        Spacer(Modifier.height(Spacing.listBottom))
    }
}

@Composable
private fun SampleWeather() {
    HomeWeather(
        icon = R.drawable.icon_weather_cloudy,
        temperature = 5.4,
        condition = "Cloudy",
        forecast = sampleForecast,
    )
}

// "All rooms" is offered from Counts.allRoomsFrom rooms.
@Composable
private fun RoomsHeading(hasAllRooms: Boolean) {
    SectionHeading(text = "Rooms", link = "All rooms".takeIf { hasAllRooms })
}

@Composable
private fun EmptyHome() {
    Column(Modifier.fullBleed()) {
        HomeHeader(timeOfDay = TimeOfDay.Morning, statusParts = emptyList(), onOpenStatus = {}, onEdit = {})
        Spacer(Modifier.height(Spacing.s24))
        HomeEmpty(onAddCard = {})
        Spacer(Modifier.height(Spacing.listBottom))
    }
}

@Composable
private fun ComposedRoom(isGrouped: Boolean) {
    InRoom { hasImage ->
        TopBar(onBack = {})
        RoomHeader(
            name = ROOM,
            temperature = ROOM_TEMPERATURE,
            humidity = 46,
            hasImage = hasImage,
            content = {
                RoomLightBar(
                    light = oneLightOn,
                    onToggle = {},
                    onBrightnessChange = {},
                    onBrightnessChangeFinished = {},
                    onEdit = {},
                )
            },
        )
        Column(Modifier.padding(horizontal = Spacing.screenMargin)) {
            if (isGrouped) {
                GroupHeading(name = "Lights")
                CardGrid(roomLights)
                GroupHeading(name = "Scenes")
                CardGrid(roomScenes)
                GroupHeading(name = "Blinds")
                CardGrid(roomBlinds)
                GroupHeading(name = "Devices")
                CardGrid(roomDevices)
            } else {
                Spacer(Modifier.height(Spacing.sectionGap))
                CardGrid(roomLights.take(2) + roomBlinds + roomDevices.take(1))
            }
            Spacer(Modifier.height(Spacing.listBottom))
        }
    }
}

private typealias SizedCard = Pair<CardSize, @Composable (CardSize) -> Unit>

// Cards in the room grid of screens 0.4: small ones pair up, a wide or large one takes a row, and a
// small card before a wide one leaves its half empty; one column from TextStyles.scaleOneColumn.
@Composable
private fun CardGrid(cards: List<SizedCard>) {
    val isOneColumn = TextStyles.fontScale >= TextStyles.scaleOneColumn
    val rows = mutableListOf<List<SizedCard>>()
    cards.forEach { card ->
        val last = rows.lastOrNull()
        val pairs =
            !isOneColumn && card.first == CardSize.Small && last?.size == 1 && last.single().first == CardSize.Small
        if (pairs) rows[rows.lastIndex] = last + card else rows += listOf(card)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
        rows.forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                row.forEach { (size, card) -> Box(Modifier.weight(1f)) { card(size) } }
                if (!isOneColumn && row.size == 1 && row.single().first == CardSize.Small) Spacer(Modifier.weight(1f))
            }
        }
    }
}

private val favouriteCards: List<@Composable (CardSize) -> Unit> =
    listOf(
        { size -> Light(size = size, name = "Ceiling", isOn = true, room = "Living Room") },
        { size ->
            SwitchCard(
                name = "Coffee machine",
                icon = R.drawable.icon_outlet,
                size = size,
                isOn = false,
                watts = null,
                onToggle = {},
                onOpenUnavailable = {},
                onEdit = {},
                room = "Kitchen",
            )
        },
        { size ->
            ClimateCard(
                name = "Thermostat",
                size = size,
                activity = ClimateActivity.Heating,
                current = 20.6,
                target = 21.0,
                targetHigh = null,
                onOpenDetails = {},
                onWarmer = {},
                onCooler = {},
                onOpenUnavailable = {},
                onEdit = {},
                room = "Bedroom",
            )
        },
        { size -> Scene(size = size, name = "Movie night", room = "Living Room") },
    )

private val roomLights: List<SizedCard> =
    listOf(
        CardSize.Large to { size -> Light(size = size, name = "Ceiling", isOn = true) },
        CardSize.Small to { size ->
            Light(
                size = size,
                name = "Floor lamp",
                isOn = false,
                icon = R.drawable.icon_light_floor,
            )
        },
        CardSize.Small to { size ->
            Light(
                size = size,
                name = "Reading lamp",
                isOn = true,
                icon = R.drawable.icon_light_desk,
            )
        },
        CardSize.Wide to { size ->
            Light(
                size = size,
                name = LONG_NAME_ENGLISH,
                isOn = false,
                icon = R.drawable.icon_light_floor,
            )
        },
    )

private val roomScenes: List<SizedCard> =
    listOf(
        CardSize.Small to { size -> Scene(size = size, name = "Movie night") },
        CardSize.Small to { size -> Scene(size = size, name = "Reading", icon = R.drawable.icon_scene_reading) },
    )

private val roomBlinds: List<SizedCard> =
    listOf(
        CardSize.Wide to { size ->
            CoverCard(
                name = "Blind",
                icon = R.drawable.icon_blind,
                size = size,
                position = 60,
                isOpen = true,
                isOpening = false,
                isClosing = false,
                isHoldSurface = false,
                onOpen = {},
                onClose = {},
                onStop = {},
                onOpenDetails = {},
                onOpenHoldConfirm = {},
                onOpenUnavailable = {},
                onEdit = {},
            )
        },
    )

private val roomDevices: List<SizedCard> =
    listOf(
        CardSize.Small to { size ->
            SensorCard(
                name = "Air quality",
                icon = R.drawable.icon_air,
                size = size,
                value = 640.0,
                text = null,
                unit = "ppm",
                precision = null,
                isTemperature = false,
                onOpenDetails = {},
                onOpenUnavailable = {},
                onEdit = {},
            )
        },
    )

@Composable
private fun Light(
    size: CardSize,
    name: String,
    isOn: Boolean,
    room: String? = null,
    icon: Int = R.drawable.icon_light_ceiling,
) {
    LightCard(
        name = name,
        icon = icon,
        size = size,
        isOn = isOn,
        brightness = 75,
        hasDetails = true,
        onToggle = {},
        onBrightnessChange = {},
        onBrightnessChangeFinished = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
    )
}

@Composable
private fun Scene(size: CardSize, name: String, room: String? = null, icon: Int = R.drawable.icon_scene_movie) {
    SceneCard(
        name = name,
        icon = icon,
        size = size,
        isRunning = false,
        onRun = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
    )
}
