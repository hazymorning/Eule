package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.room.photoScrim
import io.github.hazymorning.zuhause.design.room.roomInk
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A camera's card: its [still] fills it under the photo scrim, with the [name] and the [caption], such as the time the
 * still was taken, at its foot; a new still fades in over the last. Across the row ([isWide]) it has the still's 16:9,
 * else a card's height, [isCompact] the favourites'. Until a still has come, and while the camera cannot be reached
 * ([isOffline]), it is a quiet card with the camera glyph. A tap opens its sheet; in edit mode ([isEditing]) the grip
 * stands in its corner. [description], such as "Front Door Camera, still from 18:38", is what TalkBack says.
 */
@Composable
public fun CameraCard(
    name: String,
    caption: String,
    still: ImageBitmap?,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    isWide: Boolean = false,
    isCompact: Boolean = false,
    isOffline: Boolean = false,
    isEditing: Boolean = false,
) {
    val colours = Zuhause.colours
    val shown = still.takeUnless { isOffline }
    val padding = if (isCompact) Spacing.cardCompact else Spacing.card
    val size =
        if (isWide) {
            Modifier.aspectRatio(Sizes.stillAspect)
        } else {
            Modifier.heightIn(min = if (isCompact) Sizes.cardCompact else Sizes.card)
        }
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .then(size)
            .tappable(onTap = onTap)
            .clip(RoundedCornerShape(Radii.card))
            .background(if (isOffline) colours.surfaceMuted.copy(alpha = Alphas.offline) else colours.surfaceMuted)
            .semantics(mergeDescendants = true) { if (description != null) contentDescription = description },
    ) {
        Still(shown)
        TopLine(isGlyphShown = shown == null, isOffline = isOffline, isEditing = isEditing, padding = padding)
        Words(name = name, caption = caption, isOnPicture = shown != null, isOffline = isOffline, padding = padding)
    }
}

// The still under its scrim, fading into the next.
@Composable
private fun BoxScope.Still(still: ImageBitmap?) {
    Crossfade(
        targetState = still,
        animationSpec = Motion.fade(),
        modifier = Modifier.matchParentSize(),
        label = "still",
    ) { shown ->
        if (shown != null) {
            Box(Modifier.fillMaxSize()) {
                Image(
                    bitmap = shown,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Spacer(Modifier.fillMaxSize().background(photoScrim))
            }
        }
    }
}

// The glyph without a still and the grip in edit mode share a card's top line, as on a device card.
@Composable
private fun TopLine(isGlyphShown: Boolean, isOffline: Boolean, isEditing: Boolean, padding: Dp) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(padding).height(Sizes.cardTop),
        contentAlignment = Alignment.CenterStart,
    ) {
        if (isGlyphShown) {
            GlyphIcon(
                glyph = Glyph.Camera,
                tint = Zuhause.colours.inkMuted,
                modifier = Modifier.alpha(if (isOffline) Alphas.offline else 1f),
            )
        }
        Box(modifier = Modifier.align(Alignment.CenterEnd)) {
            GripOr(isEditing = isEditing, grip = { EditGrip(isOnPicture = !isGlyphShown) }) {}
        }
    }
}

// The name and caption at the foot, below the top line: white with a faint shadow on the still.
@Composable
private fun BoxScope.Words(name: String, caption: String, isOnPicture: Boolean, isOffline: Boolean, padding: Dp) {
    val ink = roomInk(onPicture = isOnPicture)
    Column(
        modifier =
        Modifier
            .align(Alignment.BottomStart)
            .padding(horizontal = padding)
            .padding(top = padding + Sizes.cardTop + Spacing.cardBody, bottom = padding),
    ) {
        Text(
            text = name,
            style = ink.style(Zuhause.type.name),
            colour = if (isOffline) Zuhause.colours.inkMuted else ink.strong,
            maxLines = 2,
        )
        Text(
            text = caption,
            style = ink.style(Zuhause.type.status),
            colour = ink.muted,
            maxLines = 1,
            modifier = Modifier.padding(top = Spacing.status),
        )
    }
}
