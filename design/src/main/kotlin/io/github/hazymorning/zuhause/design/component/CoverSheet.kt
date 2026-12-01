package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing

/**
 * The details sheet of a blind or curtain (components 7.6): its [position] (percent open) on the
 * cover slab, set by a vertical drag, and Open, Stop and Close beside it, each sent at once. Garage
 * doors and gates have no sheet. Unavailable, it says so in place of the controls.
 */
@Composable
public fun CoverSheet(
    name: String,
    room: String?,
    @DrawableRes icon: Int,
    position: Int,
    onPositionChange: (Int) -> Unit,
    onOpen: () -> Unit,
    onStop: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    hasBattery: Boolean = false,
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = icon, name = name, subLine = room)
        if (isUnavailable) {
            UnavailableText(hasBattery = hasBattery)
        } else {
            val condition = CardCondition(isDisabled = isDisabled, isError = isError, isPending = isPending)
            RowOrStack(
                gap = Spacing.s5,
                stackGap = Spacing.s5,
                fillsSecond = true,
                first = { CoverSlab(position = position, onPositionChange = onPositionChange, condition = condition) },
                second = { CoverButtons(onOpen = onOpen, onStop = onStop, onClose = onClose, isDisabled = isDisabled) },
            )
            if (isError) ErrorLine(text = stringResource(R.string.sheet_error, name))
        }
    }
}

// Open, Stop and Close, one under the other, full width.
@Composable
private fun CoverButtons(onOpen: () -> Unit, onStop: () -> Unit, onClose: () -> Unit, isDisabled: Boolean) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        CoverButton(
            text = R.string.sheet_cover_open,
            icon = R.drawable.icon_open,
            onTap = onOpen,
            isDisabled = isDisabled,
        )
        CoverButton(
            text = R.string.sheet_cover_stop,
            icon = R.drawable.icon_stop,
            onTap = onStop,
            isDisabled = isDisabled,
        )
        CoverButton(
            text = R.string.sheet_cover_close,
            icon = R.drawable.icon_close_cover,
            onTap = onClose,
            isDisabled = isDisabled,
        )
    }
}

@Composable
private fun CoverButton(text: Int, @DrawableRes icon: Int, onTap: () -> Unit, isDisabled: Boolean) {
    QuietButton(
        text = stringResource(text),
        onTap = onTap,
        modifier = Modifier.fillMaxWidth(),
        icon = icon,
        isLarge = true,
        isEnabled = !isDisabled,
        haptic = Haptics.run,
        contentAlignment = Alignment.Start,
    )
}
