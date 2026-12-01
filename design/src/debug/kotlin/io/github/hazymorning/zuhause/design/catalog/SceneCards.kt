package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardCondition
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.SceneCard
import io.github.hazymorning.zuhause.design.component.SceneCardContent

internal val sceneCard =
    cardEntry(
        name = "sceneCard",
        sizes = listOf(CardSize.Small, CardSize.Wide),
        specimens =
        listOf(
            CardSpecimen("rest") { size -> Scene(size = size) },
            CardSpecimen("pressed") { size -> Scene(size = size, interactionSource = rememberPressed()) },
            CardSpecimen("on · done") { size -> SceneDone(size = size) },
            CardSpecimen("on · running") { size -> Scene(size = size, isRunning = true) },
            CardSpecimen("pending") { size -> Scene(size = size, isPending = true) },
            CardSpecimen("error") { size -> Scene(size = size, isError = true) },
            CardSpecimen("disabled") { size -> Scene(size = size, isDisabled = true) },
            CardSpecimen("unavailable") { size -> Scene(size = size, isUnavailable = true) },
            CardSpecimen("favourite · done") { size -> SceneDone(size = size, room = ROOM) },
            CardSpecimen("40 characters") { size -> Scene(size = size, name = LONG_NAME_ENGLISH) },
            CardSpecimen("42 characters") { size -> Scene(size = size, name = LONG_NAME_GERMAN, isRunning = true) },
            CardSpecimen("edit mode") { size -> Scene(size = size, isEditing = true) },
            CardSpecimen("edit · hidden") { size -> Scene(size = size, isEditing = true, isHidden = true) },
        ),
        lit =
        listOf(
            "on · done",
            "on · running",
        ),
    )

@Composable
private fun Scene(
    size: CardSize,
    name: String = "Movie Night",
    isRunning: Boolean = false,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    SceneCard(
        name = name,
        icon = R.drawable.icon_scene_movie,
        size = size,
        isRunning = isRunning,
        onRun = {},
        onOpenUnavailable = {},
        onEdit = {},
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}

// Just after a confirmed run, which only time reaches.
@Composable
private fun SceneDone(size: CardSize, room: String? = null) {
    SceneCardContent(
        name = "Movie Night",
        icon = R.drawable.icon_scene_movie,
        size = size,
        isRunning = false,
        isDone = true,
        condition = CardCondition(),
        onRun = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
    )
}
