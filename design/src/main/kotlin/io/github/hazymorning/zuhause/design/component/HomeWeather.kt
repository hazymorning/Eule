package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.smallSpec
import java.time.format.TextStyle
import java.util.Locale

/**
 * The weather block on Home (components 6): the weather now (its condition's [icon], the
 * [temperature] and the [condition] text) and, at the end, as many [forecast] days from tomorrow as
 * fit, at most `Counts.forecastDays`, none from `TextStyles.scaleNoForecast`. While [isUnavailable]
 * it says so instead. It is not operable; in edit mode it is drawn at `Sizes.editScale`, a tap calls
 * [onEditTap], and hidden it is a ghost.
 */
@Suppress("LongParameterList") // The weather block takes the states of components 6.3 one by one.
@Composable
public fun HomeWeather(
    @DrawableRes icon: Int,
    temperature: Double?,
    condition: String,
    forecast: List<ForecastDay>,
    modifier: Modifier = Modifier,
    isUnavailable: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    onEditTap: () -> Unit = {},
) {
    val palette = AppTheme.palette
    val locale = LocalConfiguration.current.locales[0]
    val now = temperature?.let { Formats.weatherTemperature(value = it, locale = locale) } ?: Formats.UNKNOWN_NUMBER
    val days = if (isUnavailable || TextStyles.fontScale >= TextStyles.scaleNoForecast) emptyList() else forecast
    val description = weatherDescription(now = now, condition = condition, days = days, isUnavailable = isUnavailable)
    Row(
        modifier
            .weatherSurface(isEditing = isEditing, isHidden = isHidden, onEditTap = onEditTap)
            .clearAndSetSemantics { contentDescription = description }
            .padding(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon = if (isUnavailable) R.drawable.icon_weather_unknown else icon,
            size = scaledIconSize(IconSizes.large),
            colour = palette.onSurface,
            description = null,
        )
        Spacer(Modifier.width(Spacing.s3))
        NowAndDays(days = days, locale = locale) {
            WeatherNow(
                now = now,
                condition = condition,
                isUnavailable = isUnavailable,
                // Unavailable, no days follow and the sentence takes the whole width.
                modifier = if (isUnavailable) Modifier else Modifier.width(nowColumnWidth(locale)),
            )
        }
    }
}

// In edit mode the block is drawn at Sizes.editScale and a tap edits it; hidden, it is a ghost in a
// dashed outline.
@Composable
private fun Modifier.weatherSurface(isEditing: Boolean, isHidden: Boolean, onEditTap: () -> Unit): Modifier {
    val palette = AppTheme.palette
    val scale by animateFloatAsState(if (isEditing) Sizes.editScale else 1f, Motion.editEnter(), label = "edit")
    val ghost by animateFloatAsState(if (isHidden) Alphas.ghost else 1f, Motion.stateChange(), label = "ghost")
    val edit = if (isEditing) Modifier.tappable(onTap = onEditTap, onTapLabel = null, onEdit = null) else Modifier
    val hiddenOutline =
        Modifier.drawWithContent {
            drawContent()
            if (isHidden) drawOutline(colour = palette.outline, stroke = Strokes.hidden, radius = Radii.card)
        }
    return scale(scale)
        .then(edit)
        .fillMaxWidth()
        .heightIn(min = Sizes.weatherHeight)
        .then(hiddenOutline)
        .graphicsLayer { alpha = ghost }
        .clip(RoundedCornerShape(Radii.card))
        .drawBehind { drawRect(palette.surface) }
}

// The now column is fixed, not measured from the data, so the number of days depends only on the
// window, the font scale and the locale (components 6.2): Sizes.weatherNowText, or the width of the
// widest temperatures "−88°" and "888°" in headingL where that is wider.
@Composable
private fun nowColumnWidth(locale: Locale): Dp {
    val measurer = rememberTextMeasurer()
    val style = TextStyles.headingL
    val density = LocalDensity.current
    return remember(measurer, style, locale, density) {
        val widest =
            listOf(WIDEST_BELOW_ZERO, WIDEST_ABOVE_ZERO).maxOf { value ->
                val text = Formats.weatherTemperature(value = value, locale = locale)
                measurer.measure(text = text, style = style, softWrap = false).size.width
            }
        maxOf(a = Sizes.weatherNowText, b = with(density) { widest.toDp() })
    }
}

@Composable
private fun WeatherNow(now: String, condition: String, isUnavailable: Boolean, modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    if (isUnavailable) {
        AppText(
            text = stringResource(R.string.weather_unavailable),
            style = TextStyles.support,
            colour = palette.onSurfaceMuted,
            modifier = modifier,
        )
    } else {
        Column(modifier) {
            AppText(text = now, style = TextStyles.headingL, colour = palette.onSurface, maxLines = 1)
            AppText(text = condition, style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 2)
        }
    }
}

// The weather now ([content]), then as many days as fit after it: each day takes Sizes.forecastDay and a
// Spacing.s1 gap, and the days keep Spacing.s3 from the now column (components 6.2).
@Composable
private fun NowAndDays(days: List<ForecastDay>, locale: Locale, content: @Composable () -> Unit) {
    Layout(
        content = {
            content()
            days.take(Counts.forecastDays).forEach { ForecastDayColumn(day = it, locale = locale) }
        },
        modifier = Modifier.fillMaxWidth(),
    ) { measurables, constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val nowPlaceable = measurables.first().measure(loose)
        val dayWidth = Sizes.forecastDay.roundToPx()
        val step = dayWidth + Spacing.s1.roundToPx()
        val room = loose.maxWidth - nowPlaceable.width - Spacing.s3.roundToPx()
        val count = (room / step).coerceIn(minimumValue = 0, maximumValue = measurables.size - 1)
        val dayConstraints = loose.copy(maxWidth = dayWidth)
        val dayPlaceables = List(count) { index -> measurables[index + 1].measure(dayConstraints) }
        val height = maxOf(a = nowPlaceable.height, b = dayPlaceables.maxOfOrNull { it.height } ?: 0)
        layout(width = loose.maxWidth, height = height) {
            nowPlaceable.place(x = 0, y = (height - nowPlaceable.height) / 2)
            dayPlaceables.forEachIndexed { index, day ->
                val x = loose.maxWidth - (count - index) * step + Spacing.s1.roundToPx()
                day.place(x = x, y = (height - day.height) / 2)
            }
        }
    }
}

@Composable
private fun ForecastDayColumn(day: ForecastDay, locale: Locale) {
    val palette = AppTheme.palette
    Column(
        Modifier.width(Sizes.forecastDay),
        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AppText(
            text = Formats.weekday(day.day, locale),
            style = TextStyles.small,
            colour = palette.onSurface,
            maxLines = 1,
        )
        Icon(
            icon = day.icon,
            size = lineIconSize(IconSizes.inline, smallSpec),
            colour = palette.onSurface,
            description = null,
        )
        AppText(
            text = dayTemperature(day.high, locale),
            style = TextStyles.small,
            colour = palette.onSurface,
            maxLines = 1,
        )
        AppText(
            text = dayTemperature(day.low, locale),
            style = TextStyles.small,
            colour = palette.onSurfaceMuted,
            maxLines = 1,
        )
    }
}

private fun dayTemperature(value: Double?, locale: Locale): String =
    value?.let { Formats.weatherTemperature(value = it, locale = locale) } ?: Formats.UNKNOWN_NUMBER

// "Weather, 5 degrees, Cloudy. Tuesday, 8 to 3 degrees, …"
@Composable
private fun weatherDescription(
    now: String,
    condition: String,
    days: List<ForecastDay>,
    isUnavailable: Boolean,
): String {
    if (isUnavailable) return stringResource(R.string.weather_unavailable)
    val locale = LocalConfiguration.current.locales[0]
    val degrees = stringResource(R.string.card_degrees_description, now.removeSuffix(DEGREE))
    val spokenDays =
        days.take(Counts.forecastDays).map { day ->
            stringResource(
                R.string.weather_day_description,
                day.day.getDisplayName(TextStyle.FULL_STANDALONE, locale),
                dayTemperature(day.high, locale).removeSuffix(DEGREE),
                stringResource(R.string.card_degrees_description, dayTemperature(day.low, locale).removeSuffix(DEGREE)),
            )
        }
    return (listOf(stringResource(R.string.weather_description, degrees, condition)) + spokenDays).joinToString(". ")
}

private const val DEGREE = "°"
private const val WIDEST_BELOW_ZERO = -88.0
private const val WIDEST_ABOVE_ZERO = 888.0
