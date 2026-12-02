package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The bar of a full-screen search, frosted like a screen header: back, then the field on a muted pill, with the search
 * glyph, [placeholder] while it is empty and a button that clears it. [focus] takes the keyboard to it; the keyboard's
 * search key calls [onSearch].
 */
@Composable
public fun SearchBar(
    state: TextFieldState,
    placeholder: String,
    onBack: () -> Unit,
    focus: FocusRequester,
    modifier: Modifier = Modifier,
    onSearch: () -> Unit = {},
) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.bar)
            .hairline(colours.divider, isTop = false)
            .windowInsetsPadding(WindowInsets.statusBars)
            .padding(horizontal = Spacing.page, vertical = Spacing.headerVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.headerTitle),
    ) {
        RoundButton(
            glyph = Glyph.Back,
            description = stringResource(R.string.control_back),
            onTap = onBack,
            tone = RoundTone.Muted,
            size = Sizes.header,
        )
        BasicTextField(
            state = state,
            modifier = Modifier.weight(1f).focusRequester(focus).testTag(TestTags.SEARCH_FIELD),
            textStyle = type.row.merge(color = colours.ink),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            onKeyboardAction = { onSearch() },
            lineLimits = TextFieldLineLimits.SingleLine,
            cursorBrush = SolidColor(colours.accent),
            decorator = { field ->
                Row(
                    modifier =
                    Modifier
                        .heightIn(min = Sizes.header)
                        .background(colours.surfaceMuted, CircleShape)
                        .padding(start = Spacing.card, end = Spacing.segment),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
                ) {
                    GlyphIcon(glyph = Glyph.Search, tint = colours.inkMuted, size = Sizes.iconSmall)
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (state.text.isEmpty()) {
                            Text(text = placeholder, style = type.row, colour = colours.inkMuted, maxLines = 1)
                        }
                        field()
                    }
                    if (state.text.isNotEmpty()) {
                        RoundButton(
                            glyph = Glyph.Close,
                            description = stringResource(R.string.control_clear),
                            onTap = { state.clearText() },
                            tone = RoundTone.Clear,
                        )
                    }
                }
            },
        )
    }
}
