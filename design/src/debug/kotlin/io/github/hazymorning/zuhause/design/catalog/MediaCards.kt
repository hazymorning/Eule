package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.MediaCard
import io.github.hazymorning.zuhause.design.component.Playback

internal val mediaCard =
    cardEntry(
        name = "mediaCard",
        sizes = CardSize.entries,
        specimens =
        listOf(
            CardSpecimen("playing") { size -> Media(size = size, playback = Playback.Playing, art = sampleArt()) },
            CardSpecimen("playing · no art") { size -> Media(size = size, playback = Playback.Playing) },
            CardSpecimen("paused") { size -> Media(size = size, playback = Playback.Paused, art = sampleArt()) },
            CardSpecimen("idle") { size -> Media(size = size, playback = Playback.Idle) },
            CardSpecimen(
                "idle · source",
            ) { size -> Media(size = size, playback = Playback.Idle, source = "Live TV") },
            CardSpecimen("off") { size -> Media(size = size, playback = Playback.Off, art = sampleArt()) },
            CardSpecimen("pressed · playing") { size ->
                Media(
                    size = size,
                    playback = Playback.Playing,
                    art = sampleArt(),
                    interactionSource = rememberPressed(),
                )
            },
            CardSpecimen(
                "pressed · off",
            ) { size -> Media(size = size, playback = Playback.Off, interactionSource = rememberPressed()) },
            CardSpecimen(
                "disabled · playing",
            ) { size -> Media(size = size, playback = Playback.Playing, art = sampleArt(), isDisabled = true) },
            CardSpecimen(
                "disabled · off",
            ) { size -> Media(size = size, playback = Playback.Off, isDisabled = true) },
            CardSpecimen(
                "unavailable",
            ) { size -> Media(size = size, playback = Playback.Paused, art = sampleArt(), isUnavailable = true) },
            CardSpecimen(
                "pending · starting",
            ) { size -> Media(size = size, playback = Playback.Playing, art = sampleArt(), isPending = true) },
            CardSpecimen(
                "pending · pausing",
            ) { size -> Media(size = size, playback = Playback.Paused, art = sampleArt(), isPending = true) },
            CardSpecimen(
                "pending · switching on",
            ) { size -> Media(size = size, playback = Playback.Idle, isPending = true) },
            CardSpecimen(
                "error · playing",
            ) { size -> Media(size = size, playback = Playback.Playing, art = sampleArt(), isError = true) },
            CardSpecimen(
                "error · paused",
            ) { size -> Media(size = size, playback = Playback.Paused, art = sampleArt(), isError = true) },
            CardSpecimen(
                "favourite",
            ) { size -> Media(size = size, playback = Playback.Paused, art = sampleArt(), room = ROOM) },
            CardSpecimen("long track") { size ->
                Media(
                    size = size,
                    playback = Playback.Playing,
                    art = sampleArt(),
                    track = LONG_NAME_ENGLISH,
                )
            },
            CardSpecimen(
                "42 characters",
            ) { size -> Media(size = size, playback = Playback.Off, name = LONG_NAME_GERMAN, room = ROOM) },
            CardSpecimen(
                "edit mode",
            ) { size ->
                Media(size = size, playback = Playback.Playing, art = sampleArt(), isEditing = true)
            },
            CardSpecimen(
                "edit · hidden",
            ) { size ->
                Media(size = size, playback = Playback.Paused, isEditing = true, isHidden = true)
            },
        ),
        lit =
        listOf(
            "playing",
            "pressed · playing",
            "disabled · playing",
            "error · playing",
        ),
    )

@Composable
private fun Media(
    size: CardSize,
    playback: Playback,
    name: String = "Speaker",
    track: String = "Weightless",
    art: ImageBitmap? = null,
    source: String? = null,
    room: String? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
) {
    MediaCard(
        name = name,
        icon = R.drawable.icon_speaker,
        size = size,
        playback = playback,
        track = track,
        artist = "Marconi Union",
        source = source,
        art = art,
        canTurnOn = true,
        onPlay = {},
        onPause = {},
        onTurnOn = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
        room = room,
        isPending = isPending,
        isError = isError,
        isUnavailable = isUnavailable,
        isDisabled = isDisabled,
        interactionSource = interactionSource,
        isEditing = isEditing,
        isHidden = isHidden,
    )
}
