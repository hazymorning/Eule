package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.component.CameraCard
import io.github.hazymorning.zuhause.design.component.CardSize
import java.time.LocalTime

internal val cameraCard =
    cardEntry(
        name = "cameraCard",
        sizes = CardSize.entries,
        specimens =
        listOf(
            CardSpecimen("rest") { size -> Camera(size = size, still = sampleStill()) },
            CardSpecimen(
                "pressed",
            ) { size -> Camera(size = size, still = sampleStill(), interactionSource = rememberPressed()) },
            CardSpecimen(
                "pending · refreshing",
            ) { size -> Camera(size = size, still = sampleStill(), isRefreshing = true) },
            CardSpecimen(
                "error · old still",
            ) { size -> Camera(size = size, still = sampleStill(), isError = true) },
            CardSpecimen("error · no still") { size -> Camera(size = size, still = null, isError = true) },
            CardSpecimen(
                "disabled",
            ) { size ->
                Camera(
                    size = size,
                    still = sampleStill(),
                    time = LocalTime.parse("18:32"),
                    isDisabled = true,
                )
            },
            CardSpecimen(
                "unavailable",
            ) { size -> Camera(size = size, still = sampleStill(), isUnavailable = true) },
            CardSpecimen("favourite") { size -> Camera(size = size, still = sampleStill(), room = ROOM) },
            CardSpecimen(
                "42 characters",
            ) { size -> Camera(size = size, still = sampleStill(), name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen("edit mode") { size -> Camera(size = size, still = sampleStill(), isEditing = true) },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Camera(size = size, still = sampleStill(), isEditing = true, isHidden = true)
            },
        ),
    )

@Composable
private fun Camera(
    size: CardSize,
    still: ImageBitmap?,
    name: String = "Front Door Camera",
    time: LocalTime = LocalTime.parse("18:38"),
    room: String? = null,
    isRefreshing: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    CameraCard(
        name = name,
        size = size,
        still = still,
        stillTime = time,
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        isRefreshing = isRefreshing,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}
