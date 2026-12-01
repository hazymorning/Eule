package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Immutable
import java.time.DayOfWeek

/** One day of the forecast in the weather block: its condition's [icon], its [high] and [low]. */
@Immutable
public data class ForecastDay(
    val day: DayOfWeek,
    @param:DrawableRes val icon: Int,
    val high: Double?,
    val low: Double?,
)
