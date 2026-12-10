package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.settings.LocalIsInGroup
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.block
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * A one-line field on a block ([block]), as a key is shaped and as tall as every control: the muted [placeholder] while
 * empty, in the second ink, which keeps a text's contrast, [error] in the warning colour under it. The accent caret
 * shows where typing goes; there is no rim. [isSecret] hides what is typed (a lock's code); [isFocusedFirst] takes the
 * focus when it appears; [inputTransformation] keeps what is typed to what the field takes. A [isQuiet] field lies in a
 * control's face instead, as a box of tabs does, for a card, where a block of the card's own face would not stand out;
 * so does every field on a face that floats or is on, such as a sheet. A field with a [label] is a row as every setting
 * is: the muted label at its start, what is typed at its end in ink, a step heavier, as a row's value is, a page's
 * margin apart; where what it holds as it opens does not fit so, what is typed stands under the label, at the start, as
 * a setting's value does. It keeps that layout while typing, so that it never jumps under the fingers: what no longer
 * fits scrolls, as in every field. As a row of a group it lies on the group's face, in the group's inset.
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
    label: String? = null,
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    val shape = rounded(Radii.control)
    val isFlat = isQuiet || Zuhause.isOnSurface
    val isRow = LocalIsInGroup.current
    val inset = Zuhause.inset
    // What is typed into a named field is the row's value, and takes a value's weight.
    val typedStyle = if (label != null) type.value else type.body
    val face =
        when {
            isRow -> Modifier
            isFlat -> Modifier.clip(shape).background(Zuhause.controlFace).padding(horizontal = inset)
            else -> Modifier.block(shape).padding(horizontal = inset)
        }
    // What the field holds as it opens, by which a named field lays out once.
    val opened = remember(state) { state.text.toString() }
    val measurer = rememberTextMeasurer()
    val density = LocalDensity.current
    BoxWithConstraints(modifier = modifier.fillMaxWidth()) {
        val focus = remember { FocusRequester() }
        if (isFocusedFirst) LaunchedEffect(focus) { focus.requestFocus() }
        val isBeside =
            label == null ||
                !constraints.hasBoundedWidth ||
                with(density) {
                    val room = constraints.maxWidth - if (isRow) 0 else 2 * inset.roundToPx()
                    val words = opened.ifEmpty { placeholder }
                    measurer.wide(label, type.body) + Spacing.page.roundToPx() + measurer.wide(words, typedStyle) +
                        Sizes.caret.roundToPx() <= room
                }
        val isAtEnd = label != null && isBeside
        val decorator =
            TextFieldDecorator { inner ->
                val typed: @Composable (Modifier) -> Unit = { at ->
                    Box(modifier = at, contentAlignment = if (isAtEnd) Alignment.CenterEnd else Alignment.CenterStart) {
                        if (state.text.isEmpty()) {
                            Text(text = placeholder, style = type.body, colour = colours.textSecondary, maxLines = 1)
                        }
                        inner()
                    }
                }
                val frame = Modifier.fillMaxWidth().heightIn(min = Sizes.control).then(face)
                if (label == null) {
                    Row(
                        modifier = frame.padding(vertical = Spacing.row),
                        verticalAlignment = Alignment.CenterVertically,
                    ) { typed(Modifier.weight(1f)) }
                } else if (isBeside) {
                    Row(
                        modifier = frame.padding(vertical = Spacing.related),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.page),
                    ) {
                        Text(text = label, style = type.body, colour = colours.textSecondary, maxLines = 1)
                        typed(Modifier.weight(1f))
                    }
                } else {
                    Column(
                        modifier = frame.padding(vertical = Spacing.related),
                        verticalArrangement = Arrangement.spacedBy(Spacing.line, Alignment.CenterVertically),
                    ) {
                        Text(text = label, style = type.body, colour = colours.textSecondary)
                        typed(Modifier.fillMaxWidth())
                    }
                }
            }
        val field = Modifier.fillMaxWidth().focusRequester(focus)
        val align = if (isAtEnd) TextAlign.End else TextAlign.Start
        val style = typedStyle.merge(color = colours.textPrimary, textAlign = align)
        val cursor = SolidColor(colours.accent)
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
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
}

// How wide [text] is on one line in [style], in pixels.
private fun TextMeasurer.wide(text: String, style: TextStyle): Int =
    measure(text = text, style = style, softWrap = false, maxLines = 1).size.width
