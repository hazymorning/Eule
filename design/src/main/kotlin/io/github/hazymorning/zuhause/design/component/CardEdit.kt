package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii

/**
 * A card in edit mode (components 3.15): its [name], whether edit mode is on, whether the card is
 * hidden or picked up, its stored [size] among the [sizes] its type allows, [onEdit] (in edit mode:
 * the card edit sheet), and the edit custom actions, each null where it does not apply.
 */
@Immutable
@Suppress("LongParameterList") // One field per edit action that components 3.15 names.
internal data class CardEdit(
    val name: String,
    val isEditing: Boolean,
    val isHidden: Boolean,
    val isPickedUp: Boolean,
    val size: CardSize,
    val sizes: List<CardSize>,
    val onEdit: (() -> Unit)?,
    val onMoveEarlier: (() -> Unit)?,
    val onMoveLater: (() -> Unit)?,
    val onResize: ((CardSize) -> Unit)?,
    val onHide: (() -> Unit)?,
    val onShow: (() -> Unit)?,
    val onPin: (() -> Unit)?,
    val onUnpin: (() -> Unit)?,
) {
    companion object {
        /** A card outside edit mode, as a sheet or the catalog shows it. */
        fun resting(name: String, size: CardSize): CardEdit =
            CardEdit(
                name = name,
                isEditing = false,
                isHidden = false,
                isPickedUp = false,
                size = size,
                sizes = listOf(size),
                onEdit = null,
                onMoveEarlier = null,
                onMoveLater = null,
                onResize = null,
                onHide = null,
                onShow = null,
                onPin = null,
                onUnpin = null,
            )
    }
}

/** The sizes of a card type that has no Large (components 3.1). */
internal val smallAndWide: List<CardSize> = listOf(CardSize.Small, CardSize.Wide)

/** The edit appearance of a card: scaled in edit mode, a ghost while hidden, lifted while picked up. */
internal fun Modifier.cardEditAppearance(edit: CardEdit, colours: CardColours): Modifier =
    editAppearance(
        isEditing = edit.isEditing,
        isHidden = edit.isHidden,
        isPickedUp = edit.isPickedUp,
        radius = Radii.card,
        outline = { colours.hiddenOutline },
        mark = { colours.stateLine },
    )

/**
 * The input of a card in edit mode: a tap opens the card edit sheet, no long press (the grid picks
 * the card up), and a sideways drag is caught.
 */
internal fun Modifier.editInput(edit: CardEdit, interactionSource: MutableInteractionSource): Modifier =
    composed {
        cardInput(
            isEditing = true,
            onTap = { edit.onEdit?.invoke() },
            onTapLabel = stringResource(R.string.edit_change_action),
            onEdit = null,
            valueDrag = null,
            catchSideways = true,
            isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl,
            interactionSource = interactionSource,
        )
    }

/**
 * What TalkBack reads of a card in edit mode (components 0.3.8): "Ceiling, Wide, hidden", a Button
 * whose click is "Change", with Move earlier, Move later, the other allowed sizes, Hide or Show, and
 * Pin to favourites or Unpin.
 */
@Composable
internal fun editSemantics(edit: CardEdit): SemanticsPropertyReceiver.() -> Unit {
    val onEdit = edit.onEdit
    val sized = stringResource(R.string.edit_card_description, edit.name, stringResource(sizeName(edit.size)))
    val description =
        if (edit.isHidden) {
            stringResource(R.string.edit_card_description, sized, stringResource(R.string.edit_hidden_description))
        } else {
            sized
        }
    val change = stringResource(R.string.edit_change_action)
    val otherSizes = edit.sizes.filter { it != edit.size }.map { it to stringResource(sizeName(it)) }
    val resizes =
        edit.onResize?.let { resize -> otherSizes.map { (size, label) -> action(label) { resize(size) } } }.orEmpty()
    val moves =
        listOfNotNull(
            edit.onMoveEarlier?.let { action(stringResource(R.string.edit_move_earlier_action), it) },
            edit.onMoveLater?.let { action(stringResource(R.string.edit_move_later_action), it) },
        )
    val others =
        listOfNotNull(
            edit.onHide?.let { action(stringResource(R.string.edit_hide), it) },
            edit.onShow?.let { action(stringResource(R.string.edit_show), it) },
            edit.onPin?.let { action(stringResource(R.string.edit_pin), it) },
            edit.onUnpin?.let { action(stringResource(R.string.edit_unpin_action), it) },
        )
    val actions = moves + resizes + others
    return {
        contentDescription = description
        role = Role.Button
        onClick(label = change) {
            onEdit?.invoke()
            onEdit != null
        }
        if (actions.isNotEmpty()) customActions = actions
    }
}

private fun action(label: String, run: () -> Unit) =
    CustomAccessibilityAction(label = label) {
        run()
        true
    }
