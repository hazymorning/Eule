package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.palette.Seed

/**
 * What a tap on a room card or room tile opens in edit mode (components 7.15): Open room (it closes
 * the sheet and opens the room, still in edit mode), the name, the backdrop, Hide or Show room and
 * Reset room. A created room's reset removes it.
 */
@Composable
public fun RoomEditSheet(
    name: String,
    onOpenRoom: () -> Unit,
    nameField: TextFieldState,
    automaticName: String,
    onNameDone: () -> Unit,
    seed: Seed,
    areaPicture: ImageBitmap?,
    chosenImage: ImageBitmap?,
    backdrop: BackdropOrigin,
    onBackdropChange: (BackdropOrigin) -> Unit,
    isHidden: Boolean,
    onHide: () -> Unit,
    onShow: () -> Unit,
    hasChanges: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(
            icon = R.drawable.icon_backdrop,
            name = name,
            subLine = stringResource(R.string.edit_room),
            isSubLineName = false,
        )
        QuietButton(
            text = stringResource(R.string.edit_open_room),
            onTap = onOpenRoom,
            modifier = Modifier.fillMaxWidth(),
        )
        NameSection(field = nameField, automaticName = automaticName, onDone = onNameDone)
        SheetSection(text = stringResource(R.string.edit_backdrop))
        BackdropChoice(
            seed = seed,
            isHome = false,
            areaPicture = areaPicture,
            chosenImage = chosenImage,
            selected = backdrop,
            onChoose = onBackdropChange,
        )
        EditButtons(
            hideOrShow = stringResource(if (isHidden) R.string.edit_show_room else R.string.edit_hide_room),
            isHidden = isHidden,
            onHideOrShow = if (isHidden) onShow else onHide,
            reset = stringResource(R.string.edit_reset_room),
            hasChanges = hasChanges,
            onReset = onReset,
        )
    }
}
