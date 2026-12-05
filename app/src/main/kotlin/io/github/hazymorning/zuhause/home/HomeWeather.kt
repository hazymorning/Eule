package io.github.hazymorning.zuhause.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.weather.ForecastDay
import io.github.hazymorning.zuhause.design.weather.ForecastDays
import io.github.hazymorning.zuhause.design.weather.WeatherChip
import io.github.hazymorning.zuhause.haclient.Forecast
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import io.github.hazymorning.zuhause.sheet.weatherGlyph
import io.github.hazymorning.zuhause.sheet.weatherText
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

/**
 * A day of the forecast on Home: its [date], its [forecast], and the share of its bar its rain fills ([rain], 0 to
 * 1), null where it tells none.
 */
data class WeatherDay(val date: LocalDate, val forecast: Forecast, val rain: Float?)

/**
 * The days of [weather]'s forecast from [today] on, dated in [zone], at most two weeks. Their bars tell the chance of
 * precipitation where any day tells it, on a scale of 0 to 100 %; else, as many services outside the north tell no
 * chance, its amount, full at a rainy day's ([RAINY_DAY_MM] mm, or as much in [Weather.precipitationUnit]); never the
 * two in one row.
 */
fun weatherDays(weather: Weather, today: LocalDate, zone: ZoneId): List<WeatherDay> {
    val ahead =
        weather.daily
            .map { Instant.ofEpochMilli(it.time).atZone(zone).toLocalDate() to it }
            .filter { (date, _) -> !date.isBefore(today) }
            .take(MOST_DAYS)
    val byChance = ahead.any { (_, day) -> day.precipitationChance != null }
    val rainyDay = rainyDay(weather.precipitationUnit)
    return ahead.map { (date, day) ->
        val share =
            if (byChance) {
                day.precipitationChance?.let { it / PERCENT }
            } else {
                day.precipitation?.let { (it / rainyDay).toFloat() }
            }
        WeatherDay(date = date, forecast = day, rain = share?.coerceIn(0f, 1f))
    }
}

/** Whether [days] make a forecast worth a card: three days or more, as Home Assistant's own card asks. */
fun isForecast(days: List<WeatherDay>): Boolean = days.size >= LEAST_DAYS

/**
 * The tone of the weather in Home's head for [condition], plain while the weather is out of reach ([isUnavailable]) or not
 * known. A weather without a tone of its own takes the nearest: hail snow's, pouring rain rain's, the exceptional a
 * thunderstorm's. Wind tells nothing of the sky, so it takes the tone of the clouds the weather reports
 * ([cloudCoverage], in percent); where it reports none, Home Assistant's wind with clouds is cloudy and its wind alone
 * partly so.
 */
fun weatherTone(condition: WeatherCondition?, isUnavailable: Boolean, cloudCoverage: Double? = null): WeatherTone =
    when {
        isUnavailable -> WeatherTone.Plain
        condition in windy && cloudCoverage != null -> cloudTone(cloudCoverage)
        else -> conditionTone(condition)
    }

private val windy = setOf(WeatherCondition.Windy, WeatherCondition.WindyVariant)

private fun conditionTone(condition: WeatherCondition?): WeatherTone =
    when (condition) {
        WeatherCondition.Sunny -> WeatherTone.ClearDay
        WeatherCondition.ClearNight -> WeatherTone.ClearNight
        WeatherCondition.PartlyCloudy -> WeatherTone.PartlyCloudy
        WeatherCondition.Cloudy, WeatherCondition.WindyVariant -> WeatherTone.Cloudy
        WeatherCondition.Fog -> WeatherTone.Fog
        WeatherCondition.Rainy, WeatherCondition.Pouring -> WeatherTone.Rain
        WeatherCondition.Snowy, WeatherCondition.SnowyRainy, WeatherCondition.Hail -> WeatherTone.Snow
        WeatherCondition.Lightning, WeatherCondition.LightningRainy, WeatherCondition.Exceptional ->
            WeatherTone.Thunderstorm
        WeatherCondition.Windy -> WeatherTone.PartlyCloudy
        null -> WeatherTone.Plain
    }

// The sky by how much of it the clouds cover, in eighths as weather services tell it: up to two clear, up to six
// partly cloudy, more cloudy. Wind tells no night, so a clear sky takes the day's tone.
private fun cloudTone(coverage: Double): WeatherTone =
    when {
        coverage <= CLEAR_SKY -> WeatherTone.ClearDay
        coverage <= BROKEN_SKY -> WeatherTone.PartlyCloudy
        else -> WeatherTone.Cloudy
    }

/**
 * The weather on Home, under the favourites: where another section has its title, the weather now, its temperature and
 * its weather in words, and under it the [days] from today on, side by side on the page and joined by the line of
 * their highs, five in sight between the margins of [columns] in a row that scrolls sideways through all the forecast
 * holds; a tap on a day opens the weather ([onOpen]). A day tells its rain where it is likely enough to matter
 * ([LEAST_RAIN]). A screen reader reads the title, then each day whole: its name, its weather, its high, its low and
 * its rain.
 */
@Composable
internal fun HomeWeather(
    weather: Weather,
    days: List<WeatherDay>,
    columns: Columns,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalConfiguration.current.locales[0]
    val today = stringResource(R.string.weather_today)
    val unknown = Formats.UNKNOWN_NUMBER
    val byChance = days.any { it.forecast.precipitationChance != null }
    val tiles =
        days.mapIndexed { index, day ->
            val forecast = day.forecast
            val high = forecast.temperature?.let { Formats.weatherTemperature(it, locale) } ?: unknown
            val low = forecast.lowTemperature?.let { Formats.weatherTemperature(it, locale) } ?: unknown
            val name = if (index == 0) today else day.date.dayOfWeek.getDisplayName(TextStyle.FULL, locale)
            val weatherWords = weatherText(forecast.condition)?.let { stringResource(it) } ?: unknown
            val spokenRain =
                if (byChance) {
                    forecast.precipitationChance?.let {
                        stringResource(R.string.weather_card_chance, Formats.percentage(it, locale))
                    }
                } else {
                    forecast.precipitation?.let {
                        stringResource(R.string.weather_card_amount, amount(it, weather, precision = 1, locale = locale))
                    }
                }
            val rain =
                when {
                    (day.rain ?: 0f) < LEAST_RAIN -> null
                    byChance -> forecast.precipitationChance?.let { Formats.percentage(it, locale) }
                    else -> forecast.precipitation?.let { amount(it, weather, precision = 0, locale = locale) }
                }
            ForecastDay(
                day = if (index == 0) today else Formats.weekday(day.date.dayOfWeek, locale),
                glyph = weatherGlyph(forecast.condition),
                high = high,
                low = low,
                description =
                listOfNotNull(stringResource(R.string.weather_card_day, name, weatherWords, high, low), spokenRain)
                    .joinToString(separator = ", "),
                warmth = forecast.temperature,
                rain = rain,
            )
        }
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(
            title = weatherNow(weather, days).joinToString(Formats.SEPARATOR),
            modifier = Modifier.padding(horizontal = Spacing.page),
        )
        ForecastDays(days = tiles, columns = columns, onTap = onOpen)
    }
}

/**
 * The weather now at the end of Home's head: the glyph of [weather]'s condition beside the temperature outside, on the
 * face of its tone, plain while the weather is out of reach ([isUnavailable]); a tap opens the weather ([onOpen]).
 */
@Composable
internal fun HomeWeatherChip(weather: Weather, isUnavailable: Boolean, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val now = weatherNow(weather, days = emptyList())
    WeatherChip(
        temperature = now.first(),
        glyph = weatherGlyph(weather.condition),
        tone = weatherTone(weather.condition, isUnavailable, weather.cloudCoverage),
        description =
        listOf(stringResource(R.string.weather_card_now, now.first())).plus(now.drop(1)).joinToString(separator = ", "),
        onTap = onOpen,
        modifier = modifier,
    )
}

/**
 * The weather now as it reads, wherever it heads something: its temperature, then its weather in words where that is
 * known, or that it is out of reach ([isUnavailable]); where the weather reports neither, today's of the forecast
 * [days] stand in.
 */
@Composable
internal fun weatherNow(weather: Weather, days: List<WeatherDay>, isUnavailable: Boolean = false): List<String> {
    val locale = LocalConfiguration.current.locales[0]
    val today = days.firstOrNull()?.forecast
    val temperature = (weather.temperature ?: today?.temperature)?.let { Formats.weatherTemperature(it, locale) }
    val condition =
        if (isUnavailable) {
            stringResource(R.string.connection_unreachable)
        } else {
            weatherText(weather.condition ?: today?.condition)?.let { stringResource(it) }
        }
    return listOfNotNull(temperature ?: Formats.UNKNOWN_NUMBER, condition)
}

private fun amount(value: Double, weather: Weather, precision: Int, locale: Locale): String =
    Formats.valueWithUnit(value = value, unit = weather.precipitationUnit, precision = precision, locale = locale)

// How much precipitation fills a day's bar: a rainy day's, in millimetres, centimetres or inches.
private fun rainyDay(unit: String?): Double =
    when (unit?.trim()?.lowercase()) {
        "in" -> RAINY_DAY_MM / MM_PER_INCH
        "cm" -> RAINY_DAY_MM / MM_PER_CM
        else -> RAINY_DAY_MM
    }

// Two weeks of days, as far as a forecast reaches at most.
private const val MOST_DAYS = 14

// The share of the sky, in percent, that clouds cover at most where it is clear (two eighths) and where it is partly
// cloudy (six eighths).
private const val CLEAR_SKY = 25.0
private const val BROKEN_SKY = 75.0

// Fewer days than these are no forecast to speak of.
private const val LEAST_DAYS = 3

private const val PERCENT = 100f

// The least rain a day on the card tells: a chance of a fifth, or a fifth of a rainy day's amount.
private const val LEAST_RAIN = 0.2f

/** The amount of a rainy day, in millimetres, which fills a day's bar. */
const val RAINY_DAY_MM = 10.0
private const val MM_PER_INCH = 25.4
private const val MM_PER_CM = 10.0
