package io.github.hazymorning.zuhause.edit

import android.graphics.Bitmap
import android.graphics.Rect
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.core.net.toUri
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.edit.PictureCrop
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.state.StatusNote
import io.github.hazymorning.zuhause.design.theme.Pictures
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.room.LocalOwnPictures
import io.github.hazymorning.zuhause.sheet.SheetKey
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import io.github.hazymorning.zuhause.design.R as DesignR

/**
 * The part of a picked photo a room shows: the photo fills a frame shaped as a room's head, and a drag chooses the
 * part. "Use picture" makes that part, scaled down, the room's picture, for everyone in the home where that can be
 * (useRoomPicture); then, as after Cancel, [onDone] lets the sheet go.
 */
@Composable
internal fun cropPage(app: App, key: SheetKey.Crop, onDone: () -> Unit): EditPage {
    val context = LocalContext.current
    val pictures = LocalOwnPictures.current
    val scope = rememberCoroutineScope()
    val picked by produceState<Picked>(Picked.Opening, key.picture, pictures) {
        val bitmap = pictures?.open(context.contentResolver, key.picture.toUri())
        value = if (bitmap == null) Picked.Failed else Picked.Open(bitmap, bitmap.asImageBitmap())
    }
    var position by remember(key) { mutableStateOf(Offset(Pictures.cropStart, Pictures.cropStart)) }
    var isStoring by remember(key) { mutableStateOf(false) }
    val aspect = roomPictureAspect()
    val use: (Picked.Open) -> Unit = { open ->
        isStoring = true
        scope.launch {
            val crop = cropOf(picture = open.bitmap, aspect = aspect, position = position)
            val jpeg = pictures?.jpeg(open.bitmap, crop)
            if (jpeg != null) app.useRoomPicture(key.room, jpeg, pictures)
            onDone()
        }
    }
    return EditPage(title = stringResource(R.string.edit_crop_heading), subtitle = null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            Crop(picked = picked, aspect = aspect, position = position, onPositionChange = { position = it })
            (picked as? Picked.Open)?.let { open ->
                WideButton(text = stringResource(R.string.edit_crop_use), isPending = isStoring, onTap = { use(open) })
            }
            WideButton(text = stringResource(DesignR.string.control_cancel), onTap = onDone, isQuiet = true)
        }
    }
}

// The picked photo in its frame once open, a muted frame while it opens, or why it cannot be shown.
@Composable
private fun Crop(picked: Picked, aspect: Float, position: Offset, onPositionChange: (Offset) -> Unit) {
    when (picked) {
        Picked.Opening -> {
            Box(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(aspect)
                    .background(Zuhause.controlFace, RoundedCornerShape(concentric(Radii.card))),
            )
        }

        Picked.Failed -> {
            StatusNote(text = stringResource(R.string.edit_crop_failed), glyph = Glyph.Image)
        }

        is Picked.Open -> {
            PictureCrop(
                picture = picked.image,
                aspect = aspect,
                position = position,
                onPositionChange = onPositionChange,
            )
            Text(
                text = stringResource(R.string.edit_crop_hint),
                style = Zuhause.type.label,
                colour = Zuhause.colours.textSecondary,
            )
        }
    }
}

// A picked photo while it opens, once open (for cropping and for the screen), or when it cannot be read.
private sealed interface Picked {
    data object Opening : Picked

    data object Failed : Picked

    data class Open(val bitmap: Bitmap, val image: ImageBitmap) : Picked
}

// A room picture's width to its height as the room's head shows it, the widest of its places: the screen's width by
// the head's height. The room's card and tile show a middle part of it.
@Composable
private fun roomPictureAspect(): Float {
    val width = LocalWindowInfo.current.containerSize.width
    val height = with(LocalDensity.current) { Sizes.roomHero.toPx() }
    return width / height
}

// The part of [picture] a frame of [aspect] shows at [position]: as wide or as tall as the picture, placed in what
// is left over.
private fun cropOf(picture: Bitmap, aspect: Float, position: Offset): Rect {
    val width = minOf(a = picture.width.toFloat(), b = picture.height * aspect)
    val height = width / aspect
    val left = ((picture.width - width) * position.x).roundToInt()
    val top = ((picture.height - height) * position.y).roundToInt()
    return Rect(
        left,
        top,
        (left + width.roundToInt()).coerceAtMost(picture.width),
        (top + height.roundToInt()).coerceAtMost(picture.height),
    )
}
