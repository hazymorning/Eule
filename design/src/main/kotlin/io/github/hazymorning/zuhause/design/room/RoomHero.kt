package io.github.hazymorning.zuhause.design.room

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The edge-to-edge head of a room, under the status bar: back, the [floor], the room's [name] and
 * its [climate] line over its [picture] or [tone].
 */
@Composable
public fun RoomHero(
    name: String,
    tone: RoomTone,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    floor: String? = null,
    climate: String? = null,
) {
    val ink = roomInk(onPicture = picture != null)
    Box(modifier = modifier.fillMaxWidth().heightIn(min = Sizes.roomHero)) {
        RoomBackdrop(picture = picture, tone = tone)
        Column(
            modifier =
            Modifier
                .matchParentSize()
                .windowInsetsPadding(WindowInsets.statusBars)
                .padding(horizontal = Spacing.heroHorizontal, vertical = Spacing.heroVertical),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                RoundButton(
                    glyph = Glyph.Back,
                    description = stringResource(R.string.control_back),
                    onTap = onBack,
                    tone = if (picture != null) RoundTone.Photo else RoundTone.Muted,
                    size = Sizes.header,
                )
                Spacer(Modifier.weight(1f))
                if (floor != null) FloorLabel(floor = floor, onPicture = picture != null)
            }
            Column(modifier = Modifier.padding(top = Spacing.section)) {
                Text(
                    text = name,
                    style = ink.style(Zuhause.type.hero),
                    colour = ink.strong,
                    modifier = Modifier.semantics { heading() },
                )
                if (climate != null) {
                    Text(
                        text = climate,
                        style = ink.style(Zuhause.type.subtitle),
                        colour = ink.muted,
                        modifier = Modifier.padding(top = Spacing.buttons),
                    )
                }
            }
        }
    }
}

// On a picture the floor sits on a dark label, as the back button does, so it reads on any picture.
@Composable
private fun FloorLabel(floor: String, onPicture: Boolean) {
    if (onPicture) {
        Text(
            text = floor,
            style = Zuhause.type.small,
            colour = FixedColours.onPhoto,
            maxLines = 1,
            modifier =
            Modifier
                .background(FixedColours.photoControl, RoundedCornerShape(Radii.chip))
                .padding(horizontal = Spacing.photoLabelHorizontal, vertical = Spacing.photoLabelVertical),
        )
    } else {
        Text(text = floor, style = Zuhause.type.small, colour = Zuhause.colours.inkMuted, maxLines = 1)
    }
}
