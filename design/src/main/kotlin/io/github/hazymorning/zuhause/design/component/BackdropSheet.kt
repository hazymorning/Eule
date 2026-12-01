package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Seed

/**
 * The edit bar's Backdrop (components 7.16). For a [room]: Automatic, From Home Assistant (when the
 * area has a [areaPicture]) and Choose image. For Home ([room] null): Automatic and Choose image,
 * then the accent, which applies app-wide at once.
 */
@Composable
public fun BackdropSheet(
    seed: Seed,
    chosenImage: ImageBitmap?,
    backdrop: BackdropOrigin,
    onBackdropChange: (BackdropOrigin) -> Unit,
    modifier: Modifier = Modifier,
    room: String? = null,
    areaPicture: ImageBitmap? = null,
    accent: Accent = Accent.Lamp,
    onAccentChange: (Accent) -> Unit = {},
) {
    val palette = AppTheme.palette
    Column(modifier.fillMaxWidth()) {
        SheetHead(
            icon = R.drawable.icon_backdrop,
            name = stringResource(if (room == null) R.string.edit_backdrop_and_accent else R.string.edit_backdrop),
            subLine = room ?: stringResource(R.string.edit_home),
            isSubLineName = room != null,
        )
        BackdropChoice(
            seed = seed,
            isHome = room == null,
            areaPicture = room?.let { areaPicture },
            chosenImage = chosenImage,
            selected = backdrop,
            onChoose = onBackdropChange,
        )
        if (room == null) {
            SheetSection(text = stringResource(R.string.edit_accent))
            AccentChoice(selected = accent, onChoose = onAccentChange)
            AppText(
                text = stringResource(R.string.edit_accent_body),
                style = TextStyles.support,
                colour = palette.onSurfaceMuted,
                modifier = Modifier.padding(top = Spacing.s2),
                maxLines = 3,
            )
        }
    }
}
