package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The details sheet of a sensor (components 7.9): the device's [readings] as name and value, its
 * other sensors and detectors included (battery and the like), and when it last changed. Read-only.
 */
@Composable
public fun SensorSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    readings: List<Pair<String, String>>,
    lastChanged: String?,
    modifier: Modifier = Modifier,
) {
    ReadingsSheet(
        name = name,
        room = room,
        icon = icon,
        readings = readings,
        lastChanged = lastChanged,
        modifier = modifier,
    )
}

/** The details sheet of a detector (components 7.9), laid out as [SensorSheet]. */
@Composable
public fun DetectorSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    readings: List<Pair<String, String>>,
    lastChanged: String?,
    modifier: Modifier = Modifier,
) {
    ReadingsSheet(
        name = name,
        room = room,
        icon = icon,
        readings = readings,
        lastChanged = lastChanged,
        modifier = modifier,
    )
}

/**
 * The details sheet of a Generic card that cannot toggle (components 7.10): its [state] as one row
 * and when it last changed.
 */
@Composable
public fun GenericSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    state: String,
    lastChanged: String?,
    modifier: Modifier = Modifier,
) {
    ReadingsSheet(
        name = name,
        room = room,
        icon = icon,
        readings = listOf(stringResource(R.string.sheet_state) to state),
        lastChanged = lastChanged,
        modifier = modifier,
    )
}

@Composable
private fun ReadingsSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    readings: List<Pair<String, String>>,
    lastChanged: String?,
    modifier: Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = icon, name = name, subLine = room)
        readings.forEachIndexed { index, (reading, value) ->
            ValueRow(name = reading, value = value, hasDivider = index > 0)
        }
        if (lastChanged != null) {
            AppText(
                text = stringResource(R.string.sheet_last_changed, lastChanged),
                style = TextStyles.support,
                colour = AppTheme.palette.onSurfaceMuted,
                modifier = Modifier.padding(top = Spacing.s2),
                maxLines = 2,
            )
        }
    }
}
