package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing

/**
 * The details sheet of a blind or curtain (components 7.6): its [position] (percent open) on the
 * cover slab, set by a vertical drag, and Open, Stop and Close beside it, each sent at once. Garage
 * doors and gates have no sheet. Where a button's word does not fit beside the slab, the buttons
 * stand under it. While [isError] (for `Timing.errorDwell`, with the real [position] back)
 * "<name> didn't respond." stands under slab and buttons, with `Haptics.error`. Unavailable, it
 * says so in place of the controls.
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
        DetailsSheetContent(
            isDisabled = isDisabled && !isUnavailable,
            head = { message ->
                SheetHead(icon = icon, name = name, subLine = message ?: room, isSubLineName = message == null)
            },
        ) {
            if (isUnavailable) {
                UnavailableText(hasBattery = hasBattery)
            } else {
                val condition = CardCondition(isDisabled = isDisabled, isError = isError, isPending = isPending)
                SlabAndButtons(
                    slab = {
                        CoverSlab(position = position, onPositionChange = onPositionChange, condition = condition)
                    },
                    buttons = { CoverButtons(onOpen = onOpen, onStop = onStop, onClose = onClose) },
                )
                ErrorHaptic(isError = isError)
                if (isError) ErrorLine(text = stringResource(R.string.sheet_error, name))
            }
        }
    }
}

// The slab with the buttons beside it, `Spacing.s5` apart, vertically centred; where a button's
// widest word does not fit beside the slab, the buttons stand under it, full width, `Spacing.s3`
// apart, the slab centred (components 7.6, 0.7).
@Composable
private fun SlabAndButtons(slab: @Composable () -> Unit, buttons: @Composable () -> Unit) {
    Layout(contents = listOf(slab, buttons)) { (slabs, buttonColumns), constraints ->
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val slabPlaceable = slabs.single().measure(loose)
        val column = buttonColumns.single()
        val width = constraints.maxWidth
        val beside = width - slabPlaceable.width - Spacing.s5.roundToPx()
        if (column.minIntrinsicWidth(Constraints.Infinity) <= beside) {
            val buttonPlaceable = column.measure(loose.copy(minWidth = beside, maxWidth = beside))
            val height = maxOf(a = slabPlaceable.height, b = buttonPlaceable.height)
            layout(width = width, height = height) {
                slabPlaceable.placeRelative(x = 0, y = (height - slabPlaceable.height) / 2)
                buttonPlaceable.placeRelative(x = width - beside, y = (height - buttonPlaceable.height) / 2)
            }
        } else {
            val gap = Spacing.s3.roundToPx()
            val buttonPlaceable = column.measure(loose.copy(minWidth = width))
            layout(width = width, height = slabPlaceable.height + gap + buttonPlaceable.height) {
                slabPlaceable.placeRelative(x = (width - slabPlaceable.width) / 2, y = 0)
                buttonPlaceable.placeRelative(x = 0, y = slabPlaceable.height + gap)
            }
        }
    }
}

// Open, Stop and Close, one under the other, full width.
@Composable
private fun CoverButtons(onOpen: () -> Unit, onStop: () -> Unit, onClose: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        CoverButton(text = R.string.sheet_cover_open, icon = R.drawable.icon_open, onTap = onOpen)
        CoverButton(text = R.string.sheet_cover_stop, icon = R.drawable.icon_stop, onTap = onStop)
        CoverButton(text = R.string.sheet_cover_close, icon = R.drawable.icon_close_cover, onTap = onClose)
    }
}

@Composable
private fun CoverButton(text: Int, @DrawableRes icon: Int, onTap: () -> Unit) {
    QuietButton(
        text = stringResource(text),
        onTap = onTap,
        modifier = Modifier.fillMaxWidth(),
        icon = icon,
        isLarge = true,
        haptic = Haptics.run,
        contentAlignment = Alignment.Start,
    )
}
