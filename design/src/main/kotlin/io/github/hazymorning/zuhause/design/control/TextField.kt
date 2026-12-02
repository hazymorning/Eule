package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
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
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A one-line field on a muted block, its rim in the accent while focused: [placeholder] while empty,
 * [error] in terracotta under it. [isSecret] hides what is typed (a lock's code); [isFocusedFirst]
 * takes the focus when it appears.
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
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val interactions = remember { MutableInteractionSource() }
    val isFocused by interactions.collectIsFocusedAsState()
    val focus = remember { FocusRequester() }
    if (isFocusedFirst) LaunchedEffect(focus) { focus.requestFocus() }
    val shape = RoundedCornerShape(Radii.block)
    val decorator =
        TextFieldDecorator { inner ->
            Box(
                modifier =
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = Sizes.touch)
                    .background(colours.surfaceMuted, shape)
                    .border(Sizes.hairline, if (isFocused) colours.accent else colours.rim, shape)
                    .padding(horizontal = Spacing.card, vertical = Spacing.row),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (state.text.isEmpty()) {
                    Text(text = placeholder, style = type.row, colour = colours.inkMuted, maxLines = 1)
                }
                inner()
            }
        }
    val field = Modifier.fillMaxWidth().focusRequester(focus)
    val style = type.row.merge(color = colours.ink)
    val cursor = SolidColor(colours.accent)
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.label)) {
        if (isSecret) {
            BasicSecureTextField(
                state = state,
                modifier = field,
                textStyle = style,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onImeAction,
                interactionSource = interactions,
                cursorBrush = cursor,
                decorator = decorator,
            )
        } else {
            BasicTextField(
                state = state,
                modifier = field,
                textStyle = style,
                keyboardOptions = keyboardOptions,
                onKeyboardAction = onImeAction,
                lineLimits = TextFieldLineLimits.SingleLine,
                interactionSource = interactions,
                cursorBrush = cursor,
                decorator = decorator,
            )
        }
        if (error != null) Text(text = error, style = type.label, colour = colours.warning)
    }
}
