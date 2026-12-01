package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.DropSlot
import io.github.hazymorning.zuhause.design.component.EditBar
import io.github.hazymorning.zuhause.design.component.EditHeader
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.editAppearance

internal val editBar =
    entry(
        "editBar",
        "entries" to @Composable {
            Specimens(
                "Home" to @Composable {
                    Bar {
                        EditBar(
                            isEditing = true,
                            undoLine = null,
                            onUndo = {},
                            onAddCard = {},
                            onBackdrop = {},
                            onReset = {},
                            onSettings = {},
                        )
                    }
                },
                "room" to @Composable {
                    Bar {
                        EditBar(
                            isEditing = true,
                            undoLine = null,
                            onUndo = {},
                            onAddCard = {},
                            onNewGroup = {},
                            onBackdrop = {},
                            onResetRoom = {},
                        )
                    }
                },
                "All rooms" to @Composable {
                    Bar {
                        EditBar(
                            isEditing = true,
                            undoLine = null,
                            onUndo = {},
                            onNewRoom = {},
                            onReset = {},
                        )
                    }
                },
                PRESSED_STATE to @Composable {
                    Bar {
                        PressedHost {
                            EditBar(
                                isEditing = true,
                                undoLine = null,
                                onUndo = {},
                                onNewRoom = {},
                                onReset = {},
                            )
                        }
                    }
                },
            )
        },
        "undoLine" to @Composable {
            Specimens(
                "after a reset" to @Composable {
                    Bar {
                        EditBar(
                            isEditing = true,
                            undoLine = "Living Room reset",
                            onUndo = {},
                            onAddCard = {},
                            onBackdrop = {},
                            onReset = {},
                            onSettings = {},
                        )
                    }
                },
                FORTY_TWO to @Composable {
                    Bar {
                        EditBar(
                            isEditing = true,
                            undoLine = "$LONG_NAME_GERMAN ausgeblendet",
                            onUndo = {},
                            onAddCard = {},
                            onNewGroup = {},
                            onBackdrop = {},
                            onResetRoom = {},
                        )
                    }
                },
            )
        },
    )

// The bar at the window's width, as at the bottom of a screen.
@Composable
private fun Bar(content: @Composable () -> Unit) {
    Box(Modifier.fullWindowWidth()) { content() }
}

internal val editHeader =
    entry(
        "editHeader",
        STATES to @Composable {
            Specimens(
                "Home · nothing to undo" to @Composable { EditHeader(canUndo = false, onUndo = {}, onDone = {}) },
                "Home · undo" to @Composable { EditHeader(canUndo = true, onUndo = {}, onDone = {}) },
                "room top bar" to @Composable { EditHeader(canUndo = true, onUndo = {}, onDone = {}, onBack = {}) },
                PRESSED_STATE to @Composable {
                    PressedHost {
                        EditHeader(
                            canUndo = true,
                            onUndo = {},
                            onDone = {},
                            onBack = {},
                        )
                    }
                },
            )
        },
    )

internal val editAppearance =
    entry(
        "editAppearance",
        "cards" to @Composable {
            Specimens(
                "edit mode · on · hidden" to @Composable {
                    GridPair(
                        first = { EditCard(isOn = true, isHidden = false, isPickedUp = false) },
                        second = { EditCard(isOn = false, isHidden = true, isPickedUp = false) },
                    )
                },
                "picked up · drop slot" to @Composable {
                    GridPair(
                        first = { EditCard(isOn = true, isHidden = false, isPickedUp = true) },
                        second = {
                            DropSlot(
                                radius = Radii.card,
                                modifier = Modifier.fillMaxWidth().height(Sizes.cardHeightSmall),
                            )
                        },
                    )
                },
                "wide · hidden" to @Composable {
                    LightCard(
                        name = "Ceiling",
                        icon = R.drawable.icon_light_ceiling,
                        size = CardSize.Wide,
                        isOn = true,
                        brightness = 60,
                        hasDetails = false,
                        onToggle = {},
                        onBrightnessChange = {},
                        onBrightnessChangeFinished = {},
                        onOpenDetails = {},
                        onOpenUnavailable = {},
                        onEdit = null,
                        modifier =
                        Modifier.editAppearance(
                            isEditing = true,
                            isHidden = true,
                            isPickedUp = false,
                            radius = Radii.card,
                        ),
                    )
                },
                "empty group" to @Composable {
                    GridPair(
                        first = {
                            DropSlot(
                                radius = Radii.card,
                                modifier = Modifier.fillMaxWidth().height(Sizes.cardHeightSmall),
                            )
                        },
                    )
                },
            )
        },
    )

// Two small cards side by side, as in a grid of two columns.
@Composable
private fun GridPair(first: @Composable () -> Unit, second: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
        Column(Modifier.weight(1f)) { first() }
        Column(Modifier.weight(1f)) { second() }
    }
}

@Composable
private fun EditCard(isOn: Boolean, isHidden: Boolean, isPickedUp: Boolean) {
    LightCard(
        name = "Ceiling",
        icon = R.drawable.icon_light_ceiling,
        size = CardSize.Small,
        isOn = isOn,
        brightness = 60,
        hasDetails = false,
        onToggle = {},
        onBrightnessChange = {},
        onBrightnessChangeFinished = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = null,
        modifier =
        Modifier.editAppearance(
            isEditing = true,
            isHidden = isHidden,
            isPickedUp = isPickedUp,
            radius = Radii.card,
        ),
    )
}
