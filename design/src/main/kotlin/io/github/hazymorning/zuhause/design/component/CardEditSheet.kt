package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing

/**
 * What a tap on a card opens in edit mode (components 7.14). Every change applies at once.
 * [nameField] holds the name; [onNameDone] stores it when the field loses focus or Done is typed
 * (the caller also stores it when the sheet closes), and an empty name returns to [automaticName].
 * [icons] are the type's icons, the automatic one first. [sizes] are the type's allowed sizes; null
 * for a favourite on Home, which has no Size and hides from the favourites only. Room opens the room
 * picker in place of this sheet. Hide, Show and Reset card apply, close the sheet and offer Undo.
 */
@Composable
public fun CardEditSheet(
    name: String,
    typeName: String,
    room: String?,
    nameField: TextFieldState,
    automaticName: String,
    onNameDone: () -> Unit,
    @DrawableRes icons: List<Int>,
    @DrawableRes icon: Int,
    onIconChange: (Int) -> Unit,
    automaticImage: AutomaticImage,
    hasImage: Boolean,
    onChooseImage: () -> Unit,
    onAutomaticImage: () -> Unit,
    sizes: List<CardSize>?,
    size: CardSize,
    onSizeChange: (CardSize) -> Unit,
    isPinned: Boolean,
    onPinChange: (Boolean) -> Unit,
    onPickRoom: () -> Unit,
    isHidden: Boolean,
    onHide: () -> Unit,
    onShow: () -> Unit,
    hasChanges: Boolean,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val parts = stringResource(R.string.app_parts, typeName, room.orEmpty())
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = icon, name = name, subLine = if (room == null) typeName else parts)
        NameSection(field = nameField, automaticName = automaticName, onDone = onNameDone)
        SheetSection(
            text = stringResource(R.string.edit_icon),
            aside = stringResource(R.string.edit_automatic_value, stringResource(iconName(icons.first()))),
        )
        IconChoice(icons = icons, selected = icon, onChoose = onIconChange)
        ImageSection(
            automaticImage = automaticImage,
            hasImage = hasImage,
            onChoose = onChooseImage,
            onAutomatic = onAutomaticImage,
        )
        if (sizes != null) {
            SheetSection(text = stringResource(R.string.edit_size))
            SizeChoice(sizes = sizes, selected = size, onChoose = onSizeChange)
        }
        ToggleRow(
            name = stringResource(R.string.edit_pin),
            subLine = stringResource(R.string.edit_pin_body),
            isOn = isPinned,
            onToggle = { onPinChange(!isPinned) },
            modifier = Modifier.padding(top = Spacing.sheetSectionTop),
        )
        ValueRow(
            name = stringResource(R.string.edit_room),
            value = room,
            onTap = onPickRoom,
            modifier = Modifier.padding(top = Spacing.s2),
        )
        val hide = if (sizes == null) R.string.edit_hide_from_favourites else R.string.edit_hide
        EditButtons(
            hideOrShow = stringResource(if (isHidden) R.string.edit_show else hide),
            isHidden = isHidden,
            onHideOrShow = if (isHidden) onShow else onHide,
            reset = stringResource(R.string.edit_reset_card),
            hasChanges = hasChanges,
            onReset = onReset,
        )
    }
}

/** The name heading with the automatic name at its end, and the field. */
@Composable
internal fun NameSection(field: TextFieldState, automaticName: String, onDone: () -> Unit) {
    val focused = remember { BooleanArray(1) }
    SheetSection(
        text = stringResource(R.string.edit_name),
        aside = stringResource(R.string.edit_automatic_value, automaticName),
    )
    Field(
        state = field,
        // The automatic name shows only in the heading's "Automatic: …", never as a placeholder.
        placeholder = "",
        modifier =
        Modifier.onFocusChanged { focus ->
            if (focused[0] && !focus.hasFocus) onDone()
            focused[0] = focus.hasFocus
        },
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
        onImeAction = { performDefaultAction ->
            onDone()
            performDefaultAction()
        },
    )
}

@Composable
private fun ImageSection(
    automaticImage: AutomaticImage,
    hasImage: Boolean,
    onChoose: () -> Unit,
    onAutomatic: () -> Unit,
) {
    val automatic =
        when (automaticImage) {
            AutomaticImage.None -> R.string.edit_image_none
            AutomaticImage.AlbumArt -> R.string.edit_image_album_art
            AutomaticImage.CameraStill -> R.string.edit_image_camera_still
        }
    SheetSection(
        text = stringResource(R.string.edit_image),
        aside = stringResource(R.string.edit_automatic_value, stringResource(automatic)),
    )
    TileGrid(columns = if (hasImage) listOf(2, 1) else listOf(1), gap = Spacing.s3) {
        QuietButton(
            text = stringResource(R.string.edit_choose_image),
            onTap = onChoose,
            icon = R.drawable.icon_choose_image,
        )
        if (hasImage) {
            QuietButton(
                text = stringResource(R.string.edit_automatic),
                onTap = onAutomatic,
                icon = R.drawable.icon_reset,
            )
        }
    }
}

/** Hide or Show beside Reset, equal width, `Spacing.s6` above; both play `Haptics.undo`. */
@Composable
internal fun EditButtons(
    hideOrShow: String,
    isHidden: Boolean,
    onHideOrShow: () -> Unit,
    reset: String,
    hasChanges: Boolean,
    onReset: () -> Unit,
) {
    TileGrid(
        columns = listOf(2, 1),
        gap = Spacing.s3,
        modifier = Modifier.padding(top = Spacing.s6),
    ) {
        QuietButton(
            text = hideOrShow,
            onTap = onHideOrShow,
            icon = if (isHidden) R.drawable.icon_show else R.drawable.icon_hide,
            haptic = Haptics.undo,
        )
        QuietButton(
            text = reset,
            onTap = onReset,
            icon = R.drawable.icon_reset,
            isEnabled = hasChanges,
            haptic = Haptics.undo,
        )
    }
}
