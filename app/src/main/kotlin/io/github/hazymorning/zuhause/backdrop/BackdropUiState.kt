package io.github.hazymorning.zuhause.backdrop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.coroutines.flow.first

/** The backdrop of Home or a room: its stored image's record, if it has one, and its generated seed. */
data class BackdropUiState(val record: BackdropRecord?, val generated: Seed)

/** The backdrop of [room], or of Home when it is null, with the [seeds] of the generated rooms. */
fun AppState.backdropUiState(room: RoomId?, seeds: Map<RoomId, Seed>): BackdropUiState {
    val key = backdropKey(room = room, rooms = home?.rooms.orEmpty(), changes = changes.changes)
    return BackdropUiState(
        record = key?.let(backdrops::get),
        generated = room?.let(seeds::get) ?: Seed.Home,
    )
}

/** The images the backdrops load from; absent where no app runs, such as in a render. */
val LocalBackdropImages = staticCompositionLocalOf<BackdropImages?> { null }

/** What [backdrop] shows: the generated backdrop in its seed until its image is loaded off the main thread. */
@Composable
fun rememberBackdrop(backdrop: BackdropUiState): Backdrop {
    val images = LocalBackdropImages.current
    val image by produceState<BackdropImage?>(initialValue = null, backdrop.record, images) {
        val record = backdrop.record
        value = if (record == null || images == null) null else images.backdropImage(record).first()
    }
    return backdropOf(record = backdrop.record, image = image, generated = backdrop.generated)
}
