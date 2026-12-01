package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardCondition
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.HoldState
import io.github.hazymorning.zuhause.design.component.LockCard
import io.github.hazymorning.zuhause.design.component.LockCardContent
import io.github.hazymorning.zuhause.design.component.LockPosition
import io.github.hazymorning.zuhause.design.component.rememberCardMessage

internal val lockCard =
    cardEntry(
        name = "lockCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("locked") { size -> Lock(size = size, position = LockPosition.Locked) },
            CardSpecimen("unlocked") { size -> Lock(size = size, position = LockPosition.Unlocked) },
            CardSpecimen("open") { size -> Lock(size = size, position = LockPosition.Open) },
            CardSpecimen("tap · locked") { size -> LockTapped(size = size, position = LockPosition.Locked) },
            CardSpecimen("tap · unlocked") { size -> LockTapped(size = size, position = LockPosition.Unlocked) },
            CardSpecimen(
                "holdReveal · locked",
            ) { size -> LockHeld(size = size, position = LockPosition.Locked, progress = REVEAL) },
            CardSpecimen(
                "hold50 · locked",
            ) { size -> LockHeld(size = size, position = LockPosition.Locked, progress = HALF) },
            CardSpecimen(
                "holdDone · locked",
            ) { size -> LockHeld(size = size, position = LockPosition.Locked, progress = 1f) },
            CardSpecimen("drain · locked") { size ->
                LockHeld(
                    size = size,
                    position = LockPosition.Locked,
                    progress = DRAINING,
                    isHolding = false,
                )
            },
            CardSpecimen(
                "holdReveal · unlocked",
            ) { size -> LockHeld(size = size, position = LockPosition.Unlocked, progress = REVEAL_LOCK) },
            CardSpecimen(
                "hold50 · unlocked",
            ) { size -> LockHeld(size = size, position = LockPosition.Unlocked, progress = HALF) },
            CardSpecimen(
                "holdDone · unlocked",
            ) { size -> LockHeld(size = size, position = LockPosition.Unlocked, progress = 1f) },
            CardSpecimen("drain · unlocked") { size ->
                LockHeld(
                    size = size,
                    position = LockPosition.Unlocked,
                    progress = DRAINING,
                    isHolding = false,
                )
            },
            CardSpecimen(
                "pressed · locked",
            ) { size -> Lock(size = size, position = LockPosition.Locked, interactionSource = rememberPressed()) },
            CardSpecimen("pressed · unlocked") { size ->
                Lock(size = size, position = LockPosition.Unlocked, interactionSource = rememberPressed())
            },
            CardSpecimen("unlocking") { size -> Lock(size = size, position = LockPosition.Unlocking) },
            CardSpecimen("locking") { size -> Lock(size = size, position = LockPosition.Locking) },
            CardSpecimen("jammed") { size -> Lock(size = size, position = LockPosition.Jammed) },
            CardSpecimen("error") { size -> Lock(size = size, position = LockPosition.Locked, isError = true) },
            CardSpecimen(
                "disabled · locked",
            ) { size -> Lock(size = size, position = LockPosition.Locked, isDisabled = true) },
            CardSpecimen(
                "disabled · unlocked",
            ) { size -> Lock(size = size, position = LockPosition.Unlocked, isDisabled = true) },
            CardSpecimen(
                "unavailable",
            ) { size -> Lock(size = size, position = LockPosition.Locked, isUnavailable = true) },
            CardSpecimen("favourite") { size -> Lock(size = size, position = LockPosition.Locked, room = ROOM) },
            CardSpecimen(
                "42 characters",
            ) { size -> Lock(size = size, position = LockPosition.Unlocked, name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen("edit mode") { size -> Lock(size = size, position = LockPosition.Unlocked, isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Lock(size = size, position = LockPosition.Locked, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "unlocked",
            "hold50 · unlocked",
            "disabled · unlocked",
        ),
    )

@Composable
private fun Lock(
    size: CardSize,
    position: LockPosition,
    name: String = LOCK_NAME,
    room: String? = null,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    LockCard(
        name = name,
        size = size,
        position = position,
        needsCode = false,
        onLock = {},
        onUnlock = {},
        onOpenHoldConfirm = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}

// A hold at the named progress: the track appears with its ticks, fills, and drains after an early release.
@Composable
private fun LockHeld(size: CardSize, position: LockPosition, progress: Float, isHolding: Boolean = progress < 1f) {
    LockCard(
        name = LOCK_NAME,
        size = size,
        position = position,
        needsCode = false,
        onLock = {},
        onUnlock = {},
        onOpenHoldConfirm = {},
        onOpenUnavailable = {},
        onEdit = {},
        holdState = remember { HoldState(progress = progress, trackAlpha = 1f, isHolding = isHolding) },
    )
}

// Just after a tap, which explains the hold.
@Composable
private fun LockTapped(size: CardSize, position: LockPosition) {
    val explanation =
        if (position ==
            LockPosition.Locked
        ) {
            R.string.card_lock_hold_unlock
        } else {
            R.string.card_lock_hold_lock
        }
    LockCardContent(
        name = LOCK_NAME,
        size = size,
        position = position,
        condition = CardCondition(),
        message = rememberCardMessage(initial = stringResource(explanation)),
        holdState = remember { HoldState() },
        onComplete = {},
        onOpenHoldConfirm = {},
        onOpenUnavailable = {},
        onEdit = {},
    )
}

// At the default touch-and-hold setting: the reveal after 100 ms of a 1.2 s unlock and a 0.8 s lock.
private const val REVEAL = 0.083f
private const val REVEAL_LOCK = 0.125f
private const val HALF = 0.5f
private const val DRAINING = 0.3f

private const val LOCK_NAME = "Front Door Lock"
