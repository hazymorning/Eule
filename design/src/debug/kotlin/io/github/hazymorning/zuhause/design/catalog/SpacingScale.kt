package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing

@Composable
internal fun SpacingScale() {
    val tokens =
        listOf(
            "s1" to Spacing.s1,
            "s2" to Spacing.s2,
            "s3" to Spacing.s3,
            "s4" to Spacing.s4,
            "s5" to Spacing.s5,
            "s6" to Spacing.s6,
            "s8" to Spacing.s8,
            "s10" to Spacing.s10,
            "s12" to Spacing.s12,
            "s16" to Spacing.s16,
            "s24" to Spacing.s24,
            "screenMargin" to Spacing.screenMargin,
            "cardGap" to Spacing.cardGap,
            "cardPadding" to Spacing.cardPadding,
            "cardPaddingLarge" to Spacing.cardPaddingLarge,
            "cardInnerGap" to Spacing.cardInnerGap,
            "inlineGap" to Spacing.inlineGap,
            "sectionGap" to Spacing.sectionGap,
            "headingToContent" to Spacing.headingToContent,
            "blockGap" to Spacing.blockGap,
            "sheetBottom" to Spacing.sheetBottom,
            "sheetSectionTop" to Spacing.sheetSectionTop,
            "listBottom" to Spacing.listBottom,
            "roomCardPeek" to Spacing.roomCardPeek,
        )
    val fill = AppTheme.palette.litFill
    tokens.forEach { (name, value) ->
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            Note("$name · ${value.notation()}")
            Box(Modifier.width(value).height(Spacing.s2).background(fill))
        }
    }
}
