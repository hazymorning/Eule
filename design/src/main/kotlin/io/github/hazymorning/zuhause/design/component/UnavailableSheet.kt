package io.github.hazymorning.zuhause.design.component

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
 * What a tap on an unavailable card opens (components 7.12): Home Assistant has no contact with the
 * device, with one piece of advice, a new battery when [hasBattery], else power and range. OK closes it.
 */
@Composable
public fun UnavailableSheet(name: String, hasBattery: Boolean, onClose: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(
            icon = R.drawable.icon_unavailable,
            name = name,
            subLine = stringResource(R.string.card_unavailable),
            isSubLineName = false,
        )
        UnavailableText(hasBattery = hasBattery)
        MainButton(
            text = stringResource(R.string.app_ok),
            onTap = onClose,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s6),
            isLarge = true,
        )
    }
}

/** "Home Assistant has no contact with this device right now." and the advice, up to 6 lines. */
@Composable
internal fun UnavailableText(hasBattery: Boolean) {
    val advice = if (hasBattery) R.string.sheet_unavailable_advice_battery else R.string.sheet_unavailable_advice_power
    AppText(
        text = stringResource(R.string.sheet_unavailable_body) + " " + stringResource(advice),
        style = TextStyles.body,
        colour = AppTheme.palette.onSurface,
        maxLines = UNAVAILABLE_LINES,
    )
}

private const val UNAVAILABLE_LINES = 6
