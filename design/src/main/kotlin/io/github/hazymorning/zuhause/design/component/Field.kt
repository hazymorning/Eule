package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A text field (components 8.9): `surfaceField`, 56 dp high, text in `body`, [placeholder] in muted
 * while empty, a clear button while not. Focused, a 2 dp line in `selection` runs inside its edge.
 * [error] stands under it as an [ErrorLine]. With [isFocusedFirst] it takes the focus when it
 * appears; with [isSecret] it hides what is typed (a lock's code). It is one line: unfocused, a text
 * longer than the field ends with "…" (an address that [isAddress] through `Formats.address`);
 * focused, it scrolls. On a backdrop (Connect) it is filled `surface`.
 */
@Composable
public fun Field(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onImeAction: KeyboardActionHandler? = null,
    isFocusedFirst: Boolean = false,
    isSecret: Boolean = false,
    isAddress: Boolean = false,
) {
    val palette = AppTheme.palette
    // `surfaceField` in a sheet, `surface` on a backdrop (Connect's address field).
    val fill = if (LocalControlLevel.current == ControlLevel.Sheet) palette.surfaceField else palette.surface
    Column(modifier.fillMaxWidth()) {
        FieldFrame(
            state = state,
            placeholder = placeholder,
            look = FieldLook(fill = fill, radius = Radii.field, style = TextStyles.body, isAddress = isAddress),
            keyboardOptions = keyboardOptions,
            onImeAction = onImeAction,
            isFocusedFirst = isFocusedFirst,
            isSecret = isSecret,
        )
        if (error != null) ErrorLine(text = error)
    }
}

/** The search field of Add card (components 8.9): a [Field] in a pill with a search icon before the text. */
@Composable
public fun SearchField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    isFocusedFirst: Boolean = false,
) {
    FieldFrame(
        state = state,
        placeholder = placeholder,
        look =
        FieldLook(
            fill = AppTheme.palette.surfaceField,
            radius = null,
            style = TextStyles.body,
            leadingIcon = R.drawable.icon_search,
        ),
        keyboardOptions = KeyboardOptions.Default,
        onImeAction = null,
        isFocusedFirst = isFocusedFirst,
        isSecret = false,
        modifier = modifier,
    )
}

/**
 * The room's name in Edit Room (components 8.9): `surface`, 64 dp high, the name in `headingM`, a
 * pencil at the end while it is not focused. Cleared, it returns to the automatic name.
 */
@Composable
public fun RoomNameField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    onImeAction: KeyboardActionHandler? = null,
) {
    FieldFrame(
        state = state,
        placeholder = placeholder,
        look =
        FieldLook(
            fill = AppTheme.palette.surface,
            radius = Radii.field,
            style = TextStyles.headingM,
            minHeight = Sizes.buttonHeightLarge,
            restingIcon = R.drawable.icon_rename,
        ),
        keyboardOptions = KeyboardOptions.Default,
        onImeAction = onImeAction,
        isFocusedFirst = false,
        isSecret = false,
        modifier = modifier,
    )
}

/** How a field looks: its fill, corner [radius] (null: a pill), text style and icons. */
private data class FieldLook(
    val fill: Color,
    val radius: Dp?,
    val style: TextStyle,
    val minHeight: Dp = Sizes.fieldHeight,
    @param:DrawableRes val leadingIcon: Int? = null,
    @param:DrawableRes val restingIcon: Int? = null,
    val isAddress: Boolean = false,
)

@Composable
private fun FieldFrame(
    state: TextFieldState,
    placeholder: String,
    look: FieldLook,
    keyboardOptions: KeyboardOptions,
    onImeAction: KeyboardActionHandler?,
    isFocusedFirst: Boolean,
    isSecret: Boolean,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    if (isFocusedFirst) LaunchedEffect(focus) { focus.requestFocus() }
    val shape = look.radius?.let { RoundedCornerShape(it) } ?: RoundedCornerShape(Radii.full)
    val isEmpty = state.text.isEmpty()
    val decorator =
        TextFieldDecorator { inner ->
            FieldDecoration(
                look = look,
                placeholder = placeholder,
                shown = state.text.toString().takeUnless { isSecret },
                isEmpty = isEmpty,
                isFocused = isFocused,
                onClear = { state.clearText() },
                content = inner,
            )
        }
    val frame =
        modifier
            .fillMaxWidth()
            .focusRequester(focus)
            .drawBehind {
                drawOutline(shape.createOutline(size, layoutDirection, this), look.fill)
                if (isFocused) {
                    val corner = look.radius ?: (size.height / 2).toDp()
                    drawOutline(colour = palette.selection, width = Strokes.fieldFocus, radius = corner)
                }
            }
    val textStyle = look.style.copy(color = palette.onSurface)
    val cursor = SolidColor(palette.selection)
    if (isSecret) {
        BasicSecureTextField(
            state = state,
            modifier = frame,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onImeAction,
            interactionSource = interactionSource,
            cursorBrush = cursor,
            decorator = decorator,
        )
    } else {
        BasicTextField(
            state = state,
            modifier = frame,
            textStyle = textStyle,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onImeAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            interactionSource = interactionSource,
            cursorBrush = cursor,
            decorator = decorator,
        )
    }
}

// The placeholder while empty; the text, which unfocused AppText draws in place of the field's own
// ([shown]), so a long one ends with "…" at a whole glyph.
@Composable
private fun FieldText(
    look: FieldLook,
    placeholder: String,
    shown: String?,
    isEmpty: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val palette = AppTheme.palette
    Box(modifier, contentAlignment = Alignment.CenterStart) {
        if (isEmpty) AppText(text = placeholder, style = look.style, colour = palette.onSurfaceMuted, maxLines = 1)
        Box(Modifier.graphicsLayer { alpha = if (shown == null) 1f else 0f }) { content() }
        if (shown != null) {
            AppText(
                text = if (look.isAddress) Formats.address(shown) else shown,
                style = look.style,
                colour = palette.onSurface,
                maxLines = 1,
            )
        }
    }
}

// What stands around the text: the leading icon, the placeholder while empty, and the clear button or the resting icon.
@Composable
private fun FieldDecoration(
    look: FieldLook,
    placeholder: String,
    shown: String?,
    isEmpty: Boolean,
    isFocused: Boolean,
    onClear: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = AppTheme.palette
    Row(
        Modifier
            .heightIn(min = look.minHeight)
            .padding(
                start = Spacing.s4,
                end = if (isEmpty && look.restingIcon == null) Spacing.s4 else Spacing.s1,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        look.leadingIcon?.let { icon ->
            Icon(
                icon = icon,
                size = scaledIconSize(IconSizes.card),
                colour = palette.onSurface,
                description = null,
                modifier = Modifier.padding(end = Spacing.s3),
            )
        }
        // The text ends Spacing.inlineGap before the clear button or the resting icon.
        val isResting = look.restingIcon != null && !isFocused
        val hasTrailing = !isEmpty || isResting
        FieldText(
            look = look,
            placeholder = placeholder,
            shown = shown.takeUnless { isFocused || isEmpty },
            isEmpty = isEmpty,
            content = content,
            modifier = Modifier.weight(1f).padding(end = if (hasTrailing) Spacing.inlineGap else 0.dp),
        )
        when {
            look.restingIcon != null && !isFocused -> {
                Box(Modifier.padding(end = Spacing.s3)) {
                    Icon(
                        icon = look.restingIcon,
                        size = scaledIconSize(IconSizes.card),
                        colour = palette.onSurface,
                        description = null,
                    )
                }
            }

            !isEmpty -> {
                IconButtonFrame(
                    icon = R.drawable.icon_close,
                    iconSize = scaledIconSize(IconSizes.inline),
                    colour = palette.onSurfaceMuted,
                    disc = null,
                    description = stringResource(R.string.app_clear_description),
                    onTap = onClear,
                    isEnabled = true,
                    haptic = null,
                )
            }
        }
    }
}
