package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.AddCardResult
import io.github.hazymorning.zuhause.design.component.AddCardSheet
import io.github.hazymorning.zuhause.design.component.AutomaticImage
import io.github.hazymorning.zuhause.design.component.BackdropOrigin
import io.github.hazymorning.zuhause.design.component.BackdropSheet
import io.github.hazymorning.zuhause.design.component.CardEditSheet
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.CropSheet
import io.github.hazymorning.zuhause.design.component.NewGroupSheet
import io.github.hazymorning.zuhause.design.component.NewRoomSheet
import io.github.hazymorning.zuhause.design.component.ResetSheet
import io.github.hazymorning.zuhause.design.component.RoomEditSheet
import io.github.hazymorning.zuhause.design.component.RoomPickerSheet
import io.github.hazymorning.zuhause.design.component.SignOutSheet
import io.github.hazymorning.zuhause.design.component.WeatherEditSheet
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Seed

internal val cardEditSheet =
    entry(
        "cardEditSheet",
        "inRoom" to @Composable { SheetFrame { CardEdit(sizes = CardSize.entries) } },
        "favourite" to @Composable { SheetFrame { CardEdit(sizes = null, isPinned = true) } },
        "hiddenWithImage" to @Composable {
            SheetFrame {
                CardEdit(
                    sizes = CardSize.entries,
                    isHidden = true,
                    hasImage = true,
                )
            }
        },
        "longNames" to @Composable {
            SheetFrame {
                CardEdit(
                    sizes = CardSize.entries,
                    name = LONG_NAME_GERMAN,
                    room = "Kinderzimmer",
                )
            }
        },
    )

@Composable
private fun CardEdit(
    sizes: List<CardSize>?,
    name: String = FLOOR_LAMP,
    room: String = ROOM,
    isPinned: Boolean = false,
    isHidden: Boolean = false,
    hasImage: Boolean = false,
) {
    CardEditSheet(
        name = name,
        typeName = "Light",
        room = room,
        nameField = rememberTextFieldState(name),
        automaticName = name,
        onNameDone = {},
        icons = lightIcons,
        icon = R.drawable.icon_light_floor,
        onIconChange = {},
        automaticImage = AutomaticImage.None,
        hasImage = hasImage,
        onChooseImage = {},
        onAutomaticImage = {},
        sizes = sizes,
        size = CardSize.Small,
        onSizeChange = {},
        isPinned = isPinned,
        onPinChange = {},
        onPickRoom = {},
        isHidden = isHidden,
        onHide = {},
        onShow = {},
        hasChanges = hasImage,
        onReset = {},
    )
}

internal val roomEditSheet =
    entry(
        "roomEditSheet",
        "generated" to @Composable { SheetFrame { RoomEdit(backdrop = BackdropOrigin.Generated, hasPicture = false) } },
        "areaPicture" to @Composable {
            SheetFrame {
                RoomEdit(
                    backdrop = BackdropOrigin.HomeAssistant,
                    hasPicture = true,
                )
            }
        },
        "hidden" to @Composable {
            SheetFrame {
                RoomEdit(
                    backdrop = BackdropOrigin.Generated,
                    hasPicture = false,
                    isHidden = true,
                    name = LONG_NAME_GERMAN,
                )
            }
        },
    )

@Composable
private fun RoomEdit(backdrop: BackdropOrigin, hasPicture: Boolean, isHidden: Boolean = false, name: String = ROOM) {
    RoomEditSheet(
        name = name,
        onOpenRoom = {},
        nameField = rememberTextFieldState(name),
        automaticName = name,
        onNameDone = {},
        seed = sage,
        areaPicture = if (hasPicture) sampleStill() else null,
        chosenImage = null,
        backdrop = backdrop,
        onBackdropChange = {},
        isHidden = isHidden,
        onHide = {},
        onShow = {},
        hasChanges = isHidden,
        onReset = {},
    )
}

internal val backdropSheet =
    entry(
        "backdropSheet",
        "home" to @Composable {
            SheetFrame {
                BackdropSheet(
                    seed = Seed.Home,
                    chosenImage = null,
                    backdrop = BackdropOrigin.Generated,
                    onBackdropChange = {},
                    accent = Accent.Lamp,
                )
            }
        },
        "homeChosen" to @Composable {
            InAccent(Accent.Lagoon) {
                SheetFrame {
                    BackdropSheet(
                        seed = Seed.Home,
                        chosenImage = sampleStill(),
                        backdrop = BackdropOrigin.Chosen,
                        onBackdropChange = {},
                        accent = Accent.Lagoon,
                    )
                }
            }
        },
        "room" to @Composable {
            SheetFrame {
                BackdropSheet(
                    seed = sage,
                    chosenImage = null,
                    backdrop = BackdropOrigin.HomeAssistant,
                    onBackdropChange = {},
                    room = ROOM,
                    areaPicture = sampleStill(),
                )
            }
        },
    )

internal val resetSheet =
    entry(
        "resetSheet",
        "home" to @Composable {
            SheetFrame {
                ResetSheet(
                    changes = 3,
                    parts = listOf("order", "names"),
                    onReset = {},
                    everythingChanges = 9,
                    everythingRooms = 3,
                )
            }
        },
        "homeNoChanges" to @Composable { SheetFrame { ResetSheet(changes = 0, parts = emptyList(), onReset = {}) } },
        "room" to @Composable {
            SheetFrame { ResetSheet(changes = 1, parts = listOf("sizes"), onReset = {}, room = LONG_NAME_GERMAN) }
        },
    )

internal val newRoomSheet =
    entry(
        "newRoomSheet",
        "empty" to @Composable {
            SheetFrame {
                NewRoomSheet(
                    nameField = rememberTextFieldState(),
                    isDuplicate = false,
                    onCreate = {},
                )
            }
        },
        "duplicate" to @Composable {
            SheetFrame {
                NewRoomSheet(
                    nameField = rememberTextFieldState(KITCHEN),
                    isDuplicate = true,
                    onCreate = {},
                )
            }
        },
        "foundInMore" to @Composable {
            SheetFrame {
                NewRoomSheet(
                    nameField = rememberTextFieldState("Office"),
                    isDuplicate = false,
                    onCreate = {},
                    foundInMore = listOf("Bad" to 3, "Kinderzimmer" to 5, "Arbeitszimmer" to 2),
                )
            }
        },
        "group" to @Composable {
            SheetFrame {
                NewGroupSheet(
                    nameField = rememberTextFieldState("Reading"),
                    room = ROOM,
                    onCreate = {},
                )
            }
        },
    )

internal val roomPickerSheet =
    entry(
        "roomPickerSheet",
        "rooms" to @Composable {
            SheetFrame {
                RoomPickerSheet(
                    cardName = FLOOR_LAMP,
                    rooms = listOf(KITCHEN, ROOM, "Dining Room", "Bedroom", LONG_NAME_GERMAN, "More"),
                    current = 1,
                    onPick = {},
                    onNewRoom = {},
                )
            }
        },
    )

internal val addCardSheet =
    entry(
        "addCardSheet",
        "everything" to @Composable { FullHeightFrame { AddCard(query = "", results = everything) } },
        "search" to @Composable {
            FullHeightFrame {
                AddCard(
                    query = "co",
                    results = everything.filter { it.name.startsWith("Co") }.sortedBy { it.name },
                )
            }
        },
        "noMatch" to @Composable { FullHeightFrame { AddCard(query = "xyz", results = emptyList(), room = null) } },
    )

@Composable
private fun ColumnScope.AddCard(query: String, results: List<AddCardResult>, room: String? = ROOM) {
    AddCardSheet(
        query = rememberTextFieldState(query),
        results = results,
        total = 175,
        onAdd = {},
        onClose = {},
        room = room,
    )
}

private val everything =
    listOf(
        AddCardResult(
            key = 1,
            icon = R.drawable.icon_outlet,
            name = "Coffee Machine",
            lead = "Kitchen",
            value = "Off",
            room = KITCHEN,
            isAdded = false,
        ),
        AddCardResult(
            key = 2,
            icon = R.drawable.icon_light_ceiling,
            name = "Counter",
            lead = "Kitchen",
            value = "On",
            room = KITCHEN,
            isAdded = true,
        ),
        AddCardResult(
            key = 3,
            icon = R.drawable.icon_power,
            name = "Cooker Power",
            lead = "Not shown automatically",
            value = "Power",
            room = KITCHEN,
            isAdded = false,
        ),
        AddCardResult(
            key = 4,
            icon = R.drawable.icon_light_floor,
            name = FLOOR_LAMP,
            lead = "Living Room",
            value = "On",
            room = ROOM,
            isAdded = false,
        ),
        AddCardResult(
            key = 5,
            icon = R.drawable.icon_tv,
            name = LONG_NAME_ENGLISH,
            lead = "Living Room",
            value = "Off",
            room = ROOM,
            isAdded = false,
        ),
        AddCardResult(
            key = 6,
            icon = R.drawable.icon_sensor,
            name = "Corridor Sensor",
            lead = "More",
            value = "21.3°",
            room = "More",
            isAdded = false,
        ),
    )

internal val cropSheet =
    entry(
        "cropSheet",
        "backdrop" to @Composable {
            FullHeightFrame {
                CropSheet(
                    image = sampleStill(),
                    isCircle = false,
                    frameRatio = BACKDROP_RATIO,
                    onUse = {},
                    onCancel = {},
                )
            }
        },
        "cardImage" to @Composable {
            FullHeightFrame {
                CropSheet(
                    image = sampleImage(),
                    isCircle = true,
                    frameRatio = 1f,
                    onUse = {},
                    onCancel = {},
                )
            }
        },
    )

// A small phone's window, width over height.
private const val BACKDROP_RATIO = 360f / 640f

internal val weatherEditSheet =
    entry(
        "weatherEditSheet",
        "shown" to @Composable { SheetFrame { WeatherEditSheet(isHidden = false, onHide = {}, onShow = {}) } },
        "hidden" to @Composable { SheetFrame { WeatherEditSheet(isHidden = true, onHide = {}, onShow = {}) } },
    )

internal val signOutSheet =
    entry(
        "signOutSheet",
        "home" to @Composable { SheetFrame { SignOutSheet(homeName = "Maple House", onSignOut = {}, onCancel = {}) } },
        "longName" to @Composable {
            SheetFrame {
                SignOutSheet(
                    homeName = LONG_NAME_GERMAN,
                    onSignOut = {},
                    onCancel = {},
                )
            }
        },
    )
