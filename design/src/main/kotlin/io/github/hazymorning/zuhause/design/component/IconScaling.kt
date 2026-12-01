package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.supportSpec

/** An icon outside a line of text grows with the font scale up to `IconSizes.maxScale` (foundations 2.4). */
@Composable
@ReadOnlyComposable
internal fun scaledIconSize(base: Dp): Dp = base * minOf(a = TextStyles.fontScale, b = IconSizes.maxScale)

/** An icon inside a state line (`support`, `supportStrong`) grows with that line's text. */
@Composable
@ReadOnlyComposable
internal fun stateLineIconSize(base: Dp): Dp = base * minOf(a = TextStyles.fontScale, b = supportSpec.maxScale)
