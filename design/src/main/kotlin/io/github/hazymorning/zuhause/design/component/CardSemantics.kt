package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.stateDescription
import io.github.hazymorning.zuhause.design.R

/**
 * What TalkBack reads of a card (components 0.5): "Ceiling, Living Room" with the state as its state
 * description for a card that toggles ([role] `Switch`); "Blind, 60% open" (with the room on Home)
 * for the others. [actions] are offered only while the card is operable. A pending, error or
 * message line is announced as a polite live region.
 */
@Composable
internal fun cardSemantics(
    name: String,
    room: String?,
    state: String,
    role: Role?,
    condition: CardCondition,
    isAnnounced: Boolean,
    actions: List<CustomAccessibilityAction> = emptyList(),
): SemanticsPropertyReceiver.() -> Unit {
    val isSwitch = role == Role.Switch
    val description = cardDescription(name = name, room = room, state = state.takeUnless { isSwitch })
    val isLive = isAnnounced || condition.isPending || condition.isError
    return {
        contentDescription = description
        if (isSwitch) stateDescription = state
        if (role != null) this.role = role
        if (isLive) liveRegion = LiveRegionMode.Polite
        if (condition.isOperable && actions.isNotEmpty()) customActions = actions
    }
}

// "Ceiling, Living Room, on": the state is left out of a switch's description, which states it apart.
@Composable
private fun cardDescription(name: String, room: String?, state: String?): String =
    when {
        state.isNullOrEmpty() -> room?.let { stringResource(R.string.card_description, name, it) } ?: name
        room != null -> stringResource(R.string.card_description_room, name, room, state)
        else -> stringResource(R.string.card_description, name, state)
    }
