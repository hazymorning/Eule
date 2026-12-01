package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.AppText
import io.github.hazymorning.zuhause.design.component.FullHeightHead
import io.github.hazymorning.zuhause.design.component.SheetHead
import io.github.hazymorning.zuhause.design.component.SheetSection
import io.github.hazymorning.zuhause.design.component.ValueRow

internal val sheet =
    entry(
        "sheet",
        "anatomy" to @Composable {
            SheetFrame {
                SheetHead(icon = R.drawable.icon_light_floor, name = FLOOR_LAMP, subLine = ROOM)
                AppText(
                    text = "Content, with the screen margin at the sides.",
                    style = TextStyles.body,
                    colour = AppTheme.palette.onSurface,
                )
                SheetSection(text = "Section")
                ValueRow(name = "State", value = "On")
            }
        },
        "longNames" to @Composable {
            SheetFrame {
                SheetHead(icon = R.drawable.icon_light_ceiling, name = LONG_NAME_GERMAN, subLine = LONG_NAME_ENGLISH)
                SheetSection(text = "Name", aside = "Automatic: $LONG_NAME_ENGLISH")
                ValueRow(name = "State", value = "On")
            }
        },
    )

internal val fullHeightSheet =
    entry(
        "fullHeightSheet",
        "anatomy" to @Composable {
            FullHeightFrame {
                FullHeightHead(title = stringResource(R.string.edit_add_card), subLine = "To Living Room", onClose = {})
                Column { ValueRow(name = "Content scrolls under the head") }
            }
        },
    )
