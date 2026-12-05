package io.github.hazymorning.zuhause.design.room

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.navigation.titleInset
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.PictureLook
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.calmPicture

/**
 * The head of a room. With a [picture], the picture, calmed as a room card's ([calmPicture]), spans the screen under
 * the status bar, darkened quietly behind the status bar alone so the clock and icons read white, and fades into the
 * canvas at its foot, where the room's [name] and [line] stand in ink: the picture becomes the page instead of ending
 * at an edge. Without a picture the head is one line with the bar, as a tab's head is: the name large from the page's
 * margin to, where [hasPower], the bar's power button, the line under the name. While a taller bar covers the top
 * ([isUnderBar]), as edit mode's does, the name and line stand under it instead.
 */
@Composable
public fun RoomHero(
    name: String,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    line: String? = null,
    hasPower: Boolean = false,
    isUnderBar: Boolean = false,
) {
    val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    if (picture == null) {
        // The name's first line stands level with the bar's button.
        Title(
            name = name,
            line = line,
            modifier =
            if (isUnderBar) {
                modifier.padding(start = Spacing.page, end = Spacing.page, top = top + Sizes.roomBar)
            } else {
                modifier.padding(
                    start = Spacing.page,
                    end = if (hasPower) Spacing.page + Sizes.headerButton + Spacing.m else Spacing.page,
                    top = top + (Sizes.roomBar - Sizes.headerButton) / 2 + titleInset(),
                )
            },
        )
        return
    }
    val colours = Zuhause.colours
    val canvas = colours.bg
    val veil = if (colours.isDark) PictureLook.VEIL_DARK else 0f
    Box(modifier = modifier.fillMaxWidth().height(top + Sizes.roomHero)) {
        Image(
            bitmap = picture,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            colorFilter = calmPicture(),
            modifier = Modifier.matchParentSize().drawWithContent {
                drawContent()
                drawRect(FixedColours.photoScrim, alpha = veil)
            },
        )
        val scrim = top + Sizes.heroScrim
        Spacer(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(scrim)
                .background(
                    Brush.verticalGradient(
                        0f to FixedColours.photoScrim.copy(alpha = Alphas.scrimTop),
                        top / scrim to FixedColours.photoScrim.copy(alpha = Alphas.scrimTop * SCRIM_HELD),
                        1f to FixedColours.photoScrim.copy(alpha = 0f),
                    ),
                ),
        )
        Spacer(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .height(Sizes.heroFade)
                .background(
                    Brush.verticalGradient(
                        0f to canvas.copy(alpha = 0f),
                        FADE_LOW to canvas.copy(alpha = FADE_LOW_ALPHA),
                        FADE_HIGH to canvas.copy(alpha = FADE_HIGH_ALPHA),
                        1f to canvas,
                    ),
                ),
        )
        Title(
            name = name,
            line = line,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = Spacing.page, vertical = Spacing.s),
        )
    }
}

@Composable
private fun Title(name: String, line: String?, modifier: Modifier) {
    val colours = Zuhause.colours
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = name,
            style = Zuhause.type.display,
            colour = colours.textPrimary,
            maxLines = 2,
            modifier = Modifier.semantics { heading() },
        )
        if (line != null) {
            Text(
                text = line,
                style = Zuhause.type.body,
                colour = colours.textSecondary,
                maxLines = 1,
                modifier = Modifier.padding(top = Spacing.xxs),
            )
        }
    }
}

// How much of the darkening holds to the status bar's foot, before it fades out below it.
private const val SCRIM_HELD = 0.9f

// The fade's stops: the owner's design eases the picture into the canvas over the lower three quarters of its height.
private const val FADE_LOW = 0.38f
private const val FADE_LOW_ALPHA = 0.35f
private const val FADE_HIGH = 0.74f
private const val FADE_HIGH_ALPHA = 0.86f
