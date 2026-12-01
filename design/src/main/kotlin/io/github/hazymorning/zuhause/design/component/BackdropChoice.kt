package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.Seed

/**
 * The backdrops to choose from (components 8.12), as tiles 136 dp high and min(104 dp, a third of
 * the content width less two gaps) wide with their names under them, `Spacing.s4` apart from the
 * start; they wrap where a name's word needs more room. Generated ("Automatic") shows the generated palette
 * of [seed]: the room face, or on Home the wash. From Home Assistant shows [areaPicture] and is
 * offered only when there is one. Choose image shows [chosenImage] as "Your image" once there is
 * one; a tap on it opens the picker again.
 */
@Composable
internal fun BackdropChoice(
    seed: Seed,
    isHome: Boolean,
    areaPicture: ImageBitmap?,
    chosenImage: ImageBitmap?,
    selected: BackdropOrigin,
    onChoose: (BackdropOrigin) -> Unit,
    modifier: Modifier = Modifier,
) {
    val origins =
        listOfNotNull(
            BackdropOrigin.Generated,
            BackdropOrigin.HomeAssistant.takeIf { areaPicture != null },
            BackdropOrigin.Chosen,
        )
    BoxWithConstraints(modifier.fillMaxWidth()) {
        // Three tiles and two gaps fit the content width (96 dp on 360, 104 on 412 and 448).
        val tileWidth = minOf(a = Sizes.backdropTileWidth, b = (maxWidth - Spacing.s4 * 2) / ROOM_CHOICES)
        SpreadOrWrap(leastGap = Spacing.s4, wrapGap = Spacing.s3, isSpread = false) {
            origins.forEach { origin ->
                BackdropTile(
                    name = stringResource(backdropName(origin = origin, hasChosenImage = chosenImage != null)),
                    width = tileWidth,
                    isSelected = origin == selected,
                    onChoose = { onChoose(origin) },
                ) {
                    when (origin) {
                        BackdropOrigin.Generated -> GeneratedFace(seed = seed, isHome = isHome)
                        BackdropOrigin.HomeAssistant -> areaPicture?.let { Picture(it) }
                        BackdropOrigin.Chosen -> chosenImage?.let { Picture(it) } ?: ChooseFace()
                    }
                }
            }
        }
    }
}

private fun backdropName(origin: BackdropOrigin, hasChosenImage: Boolean): Int =
    when (origin) {
        BackdropOrigin.Generated -> R.string.edit_automatic
        BackdropOrigin.HomeAssistant -> R.string.edit_from_home_assistant
        BackdropOrigin.Chosen -> if (hasChosenImage) R.string.edit_your_image else R.string.edit_choose_image
    }

@Composable
private fun BackdropTile(
    name: String,
    width: Dp,
    isSelected: Boolean,
    onChoose: () -> Unit,
    content: @Composable () -> Unit,
) {
    val palette = AppTheme.palette
    val shape = RoundedCornerShape(Radii.card)
    val ring =
        Modifier.selectionRing(
            isSelected = isSelected,
            colour = palette.selection,
            gap = palette.surfaceSheet,
            radius = Radii.card,
        )
    ChoiceColumn(
        name = name,
        isSelected = isSelected,
        onChoose = onChoose,
        isEnabled = true,
        width = width,
        nameLines = Int.MAX_VALUE,
        minHeight = Sizes.backdropTileHeight,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(Sizes.backdropTileHeight)
                .then(ring)
                .clip(shape)
                .drawWithContent {
                    drawContent()
                    if (!isSelected) {
                        drawOutline(
                            colour = palette.hairline,
                            width = Strokes.hairline,
                            radius = Radii.card,
                        )
                    }
                },
            contentAlignment = Alignment.Center,
        ) { content() }
    }
}

// The generated backdrop in its own palette, whatever the backdrop shown now.
@Composable
private fun GeneratedFace(seed: Seed, isHome: Boolean) {
    AppTheme(backdrop = Backdrop.Generated(seed)) {
        val palette = AppTheme.palette
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind {
                    if (isHome) drawWash(palette) else drawRect(roomFaceBrush(palette, size))
                },
        )
    }
}

@Composable
private fun Picture(image: ImageBitmap) {
    // Drawn, not an Image: the picture's pixel size must not widen the tile.
    Box(Modifier.fillMaxSize().drawBehind { drawCentreCrop(image) })
}

@Composable
private fun ChooseFace() {
    val palette = AppTheme.palette
    Box(
        Modifier
            .fillMaxSize()
            .drawBehind { drawRect(palette.surfaceField) },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            icon = R.drawable.icon_choose_image,
            size = scaledIconSize(IconSizes.large),
            colour = palette.onSurface,
            description = null,
        )
    }
}

// The most tiles a row offers: Automatic, From Home Assistant and Choose image.
private const val ROOM_CHOICES = 3
