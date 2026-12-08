package io.github.hazymorning.zuhause.design.media

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardEnd
import io.github.hazymorning.zuhause.design.card.tileHeight
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.room.photoScrim
import io.github.hazymorning.zuhause.design.room.roomInk
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A camera's card once it has a [still]: the still fills the card under the photo scrim, as a room's photo fills the
 * room's card, with the [name] and the [caption], such as the time the still was taken, at its foot; a new still fades
 * in over the last. It is exactly as tall as every tile ([tileHeight]): the name and the caption take a line each, and
 * what runs on ends in an ellipsis. A tap opens the camera's sheet; in edit mode ([isEditing]) the grip stands at its
 * top end, where a device tile's does ([CardEnd]). [description], such as "Front Door Camera, still from 18:38", is
 * what TalkBack says.
 */
@Composable
public fun CameraCard(
    name: String,
    caption: String,
    still: ImageBitmap,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    description: String? = null,
    isEditing: Boolean = false,
) {
    val padding = Spacing.inset
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(tileHeight())
            .tappable(onTap = onTap, label = stringResource(R.string.control_details))
            .clip(rounded(Radii.card))
            .background(Zuhause.colours.surfaceOff)
            .semantics(mergeDescendants = true) { if (description != null) contentDescription = description },
    ) {
        Still(still)
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(padding)) {
            GripOr(
                isEditing = isEditing,
                grip = { CardEnd { EditGrip(tone = RoundTone.PhotoDark, size = Sizes.tileAction) } },
                content = {},
            )
        }
        Words(name = name, caption = caption, padding = padding)
    }
}

// The still, fading into the next, under the scrim that keeps the words readable.
@Composable
private fun BoxScope.Still(still: ImageBitmap) {
    Crossfade(
        targetState = still,
        animationSpec = Motion.fade(),
        modifier = Modifier.matchParentSize(),
        label = "still",
    ) { shown ->
        Image(
            bitmap = shown,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
    Spacer(Modifier.matchParentSize().background(photoScrim))
}

// The name and caption at the foot, below the line a device tile's icon stands on, white with a faint shadow as on a
// room's photo.
@Composable
private fun BoxScope.Words(name: String, caption: String, padding: Dp) {
    val ink = roomInk(onPicture = true)
    Column(
        modifier =
        Modifier
            .align(Alignment.BottomStart)
            .padding(horizontal = padding)
            .padding(top = padding + Sizes.iconBox + Spacing.related, bottom = padding),
        verticalArrangement = Arrangement.Bottom,
    ) {
        // The caption first: the name takes the room it leaves.
        Text(
            text = name,
            style = Zuhause.type.heading,
            colour = ink.strong,
            maxLines = 1,
            modifier = Modifier.weight(1f, fill = false),
        )
        Text(
            text = caption,
            style = Zuhause.type.label,
            colour = ink.muted,
            maxLines = 1,
            modifier = Modifier.padding(top = Spacing.line),
        )
    }
}
