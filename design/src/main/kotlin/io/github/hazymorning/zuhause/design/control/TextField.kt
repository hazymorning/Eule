package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raised

/**
 * A one-line field on a raised block, as a key is shaped: [placeholder] while empty, [error] in the warning colour under
 * it. The accent caret shows where typing goes; there is no rim. [isSecret] hides what is typed (a lock's code);
 * [isFocusedFirst] takes the focus when it appears; [inputTransformation] keeps what is typed to what the field takes.
 * A [isQuiet] field lies flat in a control's face instead, as a box of tabs does, for a card, where a raised block of
 * the card's own face would not stand out; so does every field on a face that floats or is on, such as a sheet.
 */
@Composable
public fun TextField(
    state: TextFieldState,
    placeholder: String,
    modifier: Modifier = Modifier,
    error: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onImeAction: KeyboardActionHandler? = null,
    isFocusedFirst: Boolean = false,
    isSecret: Boolean = false,
    inputTransformation: InputTransformation? = null,
    isQuiet: Boolean = false,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val focus = remember { FocusRequester() }
    if (isFocusedFirst) LaunchedEffect(focus) { focus.requestFocus() }
    val shape = RoundedCornerShape(concentric(Radii.key))
    val isFlat = isQuiet || Zuhause.isOnSurface
    val decorator =
        TextFieldDecorator { inner ->
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.touch)
                    .then(if (isFlat) Modifier.clip(shape).background(Zuhause.controlFace) else Modifier.raised(shape))
                    .padding(horizontal = Spacing.inset, vertical = Spacing.m),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) {
                    Text(text = placeholder, style = type.body, colour = colours.textTertiary, maxLines = 1)
                }
                inner()
            }
        }
    val field = Modifier.fillMaxWidth().focusRequester(focus)
    val style = type.body.merge(color = colours.textPrimary)
    val cursor = SolidColor(colours.accent)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        if (isSecret) {
            BasicSecureTextField(
                state = state,
                modifier = field,
                inputTransformation = inputTransformation,
                textStyle = style,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onImeAction,
                cursorBrush = cursor,
                decorator = decorator,
            )
        } else {
            BasicTextField(
                state = state,
                modifier = field,
                inputTransformation = inputTransformation,
                textStyle = style,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onImeAction,
                lineLimits = TextFieldLineLimits.SingleLine,
                cursorBrush = cursor,
                decorator = decorator,
            )
        }
        if (error != null) Text(text = error, style = type.label, colour = colours.warning)
    }
}
