package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.design.component.ForecastDay
import io.github.hazymorning.zuhause.design.component.Greeting
import io.github.hazymorning.zuhause.design.component.HomeHeader
import io.github.hazymorning.zuhause.design.component.HomeWeather
import io.github.hazymorning.zuhause.design.component.Notice
import io.github.hazymorning.zuhause.design.component.StatusLine
import io.github.hazymorning.zuhause.design.component.StatusPart
import io.github.hazymorning.zuhause.design.component.StatusPartRow
import io.github.hazymorning.zuhause.design.component.TimeOfDay
import io.github.hazymorning.zuhause.design.component.UpdateNotice
import java.time.DayOfWeek
import java.time.LocalTime

internal val greeting =
    pagedEntry(
        name = "greeting",
        states = TimeOfDay.entries.map { time -> LabelledState(time.name) { Greeting(timeOfDay = time) } },
        perPage = 4,
    )

internal val notice =
    pagedEntry(
        name = "notice",
        states =
        listOf(
            LabelledState("starting") { Notice(connection = ConnectionNotice.Starting) },
            LabelledState("reconnecting") { Notice(connection = ConnectionNotice.Reconnecting) },
            LabelledState("not reachable") { Notice(connection = ConnectionNotice.Unreachable(asOf = lastKnown)) },
            LabelledState("offline") { Notice(connection = ConnectionNotice.Offline(asOf = lastKnown)) },
            LabelledState("home only") { Notice(connection = ConnectionNotice.HomeOnly(asOf = lastKnown)) },
            LabelledState("update") { UpdateNotice(version = "0.3.0", onOpenUpdate = {}, onEdit = {}) },
        ),
        perPage = 6,
    )

internal val statusLine =
    pagedEntry(
        name = "statusLine",
        states =
        listOf(
            LabelledState("quiet") { Status() },
            LabelledState("lights on") { Status(StatusPart.LightsOn(count = 4)) },
            LabelledState("one light, one door") {
                Status(
                    StatusPart.LightsOn(count = 1),
                    StatusPart.Open(doors = listOf(PATIO_DOOR), windows = emptyList()),
                )
            },
            LabelledState("door and windows, unlocked") {
                Status(
                    StatusPart.Open(doors = listOf(PATIO_DOOR), windows = listOf("Kitchen", "Bath")),
                    StatusPart.Unlocked(locks = listOf(FRONT_DOOR_LOCK)),
                )
            },
            LabelledState("doors and windows, windows, doors") {
                Status(StatusPart.Open(doors = listOf("A", "B"), windows = listOf("C", "D", "E")))
                Status(StatusPart.Open(doors = emptyList(), windows = listOf("C", "D", "E")))
                Status(StatusPart.Open(doors = listOf("A", "B"), windows = emptyList()))
            },
            LabelledState("warnings first, and more") {
                Status(
                    StatusPart.LightsOn(count = 4),
                    StatusPart.Water(detectors = listOf("Bathroom Leak Sensor")),
                    StatusPart.Jammed(locks = listOf(FRONT_DOOR_LOCK)),
                    StatusPart.Open(doors = listOf(PATIO_DOOR), windows = listOf("Kitchen")),
                )
            },
            LabelledState("every warning counted") {
                Status(
                    StatusPart.Smoke(detectors = listOf("Hallway", "Attic")),
                    StatusPart.Gas(detectors = listOf("Kitchen Gas Sensor")),
                    StatusPart.Jammed(locks = listOf("Front", "Back")),
                )
                Status(StatusPart.Water(detectors = listOf("A", "B")), StatusPart.Unlocked(locks = listOf("A", "B")))
            },
            LabelledState("42 characters: only the name is cut") {
                Status(StatusPart.Water(detectors = listOf(LONG_NAME_GERMAN)), StatusPart.LightsOn(count = 12))
                Status(StatusPart.Jammed(locks = listOf(LONG_NAME_GERMAN)))
                Status(StatusPart.Unlocked(locks = listOf(LONG_NAME_ENGLISH)))
                Status(StatusPart.Open(doors = listOf(LONG_NAME_GERMAN), windows = listOf("Bath")))
            },
            LabelledState("pressed") { PressedStatus() },
        ),
        perPage = 5,
    )

@Composable
private fun Status(vararg parts: StatusPart) {
    StatusLine(parts = parts.toList(), onOpen = {}, onEdit = {})
}

@Composable
private fun PressedStatus() {
    val palette = AppTheme.palette
    StatusPartRow(
        name = null,
        format = "4 lights on",
        colour = palette.onSurface,
        chevron = palette.onSurfaceMuted,
        onTap = {},
        onEdit = {},
        interactionSource = rememberPressed(),
    )
    StatusPartRow(
        name = null,
        format = "Front Door Lock is jammed",
        colour = palette.warning,
        chevron = palette.warning,
        onTap = {},
        onEdit = {},
        interactionSource = rememberPressed(),
    )
}

internal val homeHeader =
    pagedEntry(
        name = "homeHeader",
        states =
        listOf(
            LabelledState("greeting") { Header() },
            LabelledState("quiet") { Header(parts = emptyList()) },
            LabelledState("reconnecting") { Header(connection = ConnectionNotice.Reconnecting) },
            LabelledState("offline") { Header(connection = ConnectionNotice.Offline(asOf = lastKnown)) },
            LabelledState("update") { Header(updateVersion = "0.3.0") },
        ),
        perPage = 5,
    )

@Composable
private fun Header(
    parts: List<StatusPart> = homeParts,
    connection: ConnectionNotice? = null,
    updateVersion: String? = null,
) {
    HomeHeader(
        timeOfDay = TimeOfDay.Evening,
        statusParts = parts,
        onOpenStatus = {},
        onEdit = {},
        connection = connection,
        updateVersion = updateVersion,
        modifier = Modifier.fullBleed(),
    )
}

internal val homeWeather =
    pagedEntry(
        name = "homeWeather",
        states =
        listOf(
            LabelledState("now and ahead") { Weather() },
            LabelledState("no forecast") { Weather(forecast = emptyList()) },
            LabelledState("condition unknown") {
                Weather(icon = R.drawable.icon_weather_unknown, condition = "–", temperature = 5.0)
            },
            LabelledState("unavailable") { Weather(isUnavailable = true) },
            LabelledState(
                "below zero",
            ) { Weather(temperature = -4.4, condition = "Snow", icon = R.drawable.icon_weather_snowy) },
            LabelledState("long condition") {
                Weather(condition = "Lightning and heavy rain with hail", icon = R.drawable.icon_weather_lightning)
            },
            LabelledState("edit mode") { Weather(isEditing = true) },
            LabelledState("edit mode · hidden") { Weather(isEditing = true, isHidden = true) },
        ),
        perPage = 8,
    )

@Composable
private fun Weather(
    icon: Int = R.drawable.icon_weather_cloudy,
    temperature: Double? = 5.4,
    condition: String = "Cloudy",
    forecast: List<ForecastDay> = sampleForecast,
    isUnavailable: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
) {
    HomeWeather(
        icon = icon,
        temperature = temperature,
        condition = condition,
        forecast = forecast,
        isUnavailable = isUnavailable,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}

internal val sampleForecast =
    listOf(
        ForecastDay(day = DayOfWeek.TUESDAY, icon = R.drawable.icon_weather_rainy, high = 8.0, low = 3.0),
        ForecastDay(day = DayOfWeek.WEDNESDAY, icon = R.drawable.icon_weather_partly_cloudy, high = 9.0, low = 2.0),
        ForecastDay(day = DayOfWeek.THURSDAY, icon = R.drawable.icon_weather_sunny, high = 11.0, low = 1.0),
        ForecastDay(day = DayOfWeek.FRIDAY, icon = R.drawable.icon_weather_snowy, high = 1.0, low = -4.0),
        ForecastDay(day = DayOfWeek.SATURDAY, icon = R.drawable.icon_weather_cloudy, high = 4.0, low = -1.0),
        ForecastDay(day = DayOfWeek.SUNDAY, icon = R.drawable.icon_weather_windy, high = 6.0, low = 0.0),
    )

internal val homeParts =
    listOf(
        StatusPart.LightsOn(count = 4),
        StatusPart.Open(doors = listOf(PATIO_DOOR), windows = listOf("Kitchen Window")),
    )

private val lastKnown = LocalTime.of(18, 32)

private const val PATIO_DOOR = "Patio Door"
private const val FRONT_DOOR_LOCK = "Front Door Lock"
