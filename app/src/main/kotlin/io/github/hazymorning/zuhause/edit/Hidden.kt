package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing

/**
 * The end of a view in edit mode: "Hidden", then [content], a [HiddenPart] for each kind of what is hidden there, the
 * parts as far apart as the cards within them.
 */
@Composable
fun HiddenSection(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(title = stringResource(R.string.edit_hidden))
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid), content = content)
    }
}

/**
 * One kind of what is hidden in a view, while it holds any ([isShown]): it folds in and out as it fills, never cutting
 * off the cards' shadows.
 */
@Composable
fun ColumnScope.HiddenPart(isShown: Boolean, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = isShown,
        enter = fadeIn(Motion.fade()) + expandVertically(Motion.state(), clip = false),
        exit = fadeOut(Motion.fade()) + shrinkVertically(Motion.state(), clip = false),
    ) { content() }
}
