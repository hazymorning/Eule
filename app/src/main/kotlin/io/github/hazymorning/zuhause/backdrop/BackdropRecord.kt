package io.github.hazymorning.zuhause.backdrop

import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.design.palette.Theme
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.Serializable

/**
 * A prepared backdrop image as stored beside its files: what the prepare step found, for the
 * [window] in dp it was prepared for, by prepare step [algorithm]. An area picture names its [room]
 * and the server's [picture] path; an image the user chose names neither.
 */
@Serializable
data class BackdropRecord(
    val key: String,
    val place: BackdropPlace,
    val hue: Float,
    val chroma: Float,
    val fits: Map<Theme, ImageFitRecord>,
    val window: WindowRecord,
    val algorithm: Int,
    val room: RoomId? = null,
    val picture: String? = null,
) {
    val seed: Seed get() = Seed(hue = hue, chroma = chroma)
}
