package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.AccentChoice
import io.github.hazymorning.zuhause.design.component.BackdropChoice
import io.github.hazymorning.zuhause.design.component.BackdropOrigin
import io.github.hazymorning.zuhause.design.component.CardCondition
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.ClimateMode
import io.github.hazymorning.zuhause.design.component.CoverSlab
import io.github.hazymorning.zuhause.design.component.IconChoice
import io.github.hazymorning.zuhause.design.component.ModeTiles
import io.github.hazymorning.zuhause.design.component.SizeChoice
import io.github.hazymorning.zuhause.design.component.Slab
import io.github.hazymorning.zuhause.design.component.StepTile
import io.github.hazymorning.zuhause.design.component.Swatch
import io.github.hazymorning.zuhause.design.component.SwatchRow
import io.github.hazymorning.zuhause.design.component.TileGrid
import io.github.hazymorning.zuhause.design.component.ValueDragState
import io.github.hazymorning.zuhause.design.palette.Accent
import io.github.hazymorning.zuhause.design.palette.Seed

internal val slab =
    entry(
        "slab",
        "brightness" to @Composable {
            SheetFrame {
                Specimens(
                    "off" to @Composable { Brightness(percent = 60, isOn = false) },
                    "on · 60%" to @Composable { Brightness(percent = 60, isOn = true) },
                    "on · 1%" to @Composable { Brightness(percent = 1, isOn = true) },
                    "on · 100%" to @Composable { Brightness(percent = 100, isOn = true) },
                    "dragging · 35%" to @Composable { Brightness(percent = 60, isOn = true, dragged = 0.35f) },
                    "dragging from off · 12%" to @Composable {
                        Brightness(
                            percent = 60,
                            isOn = false,
                            dragged = 0.12f,
                        )
                    },
                    "pending" to @Composable {
                        Brightness(
                            percent = 60,
                            isOn = true,
                            condition = CardCondition(isPending = true),
                        )
                    },
                )
            }
        },
        "brightnessStates" to @Composable {
            SheetFrame {
                Specimens(
                    ERROR to @Composable {
                        Brightness(
                            percent = 60,
                            isOn = true,
                            condition = CardCondition(isError = true),
                        )
                    },
                    "error · off" to @Composable {
                        Brightness(
                            percent = 60,
                            isOn = false,
                            condition = CardCondition(isError = true),
                        )
                    },
                    "disabled · on" to @Composable {
                        Brightness(
                            percent = 60,
                            isOn = true,
                            condition = CardCondition(isDisabled = true),
                        )
                    },
                    "disabled · off" to @Composable {
                        Brightness(
                            percent = 60,
                            isOn = false,
                            condition = CardCondition(isDisabled = true),
                        )
                    },
                )
            }
        },
        "volume" to @Composable {
            SheetFrame {
                Specimens(
                    "on · 25%" to @Composable { Volume(percent = 25, isOn = true) },
                    "off" to @Composable { Volume(percent = 25, isOn = false) },
                    "dragging · 70%" to @Composable { Volume(percent = 25, isOn = true, dragged = 0.7f) },
                )
            }
        },
    )

@Composable
private fun Brightness(
    percent: Int,
    isOn: Boolean,
    condition: CardCondition = CardCondition(),
    dragged: Float? = null,
) {
    val scope = rememberCoroutineScope()
    Slab(
        icon = R.drawable.icon_brightness,
        name = "Brightness",
        percent = percent,
        isOn = isOn,
        height = Sizes.brightnessSlabHeight,
        valueStyle = TextStyles.headingL,
        description = R.string.sheet_brightness_description,
        onChange = {},
        onChangeFinished = {},
        condition = condition,
        errorText = stringResource(R.string.sheet_error, "Ceiling"),
        offText = stringResource(R.string.card_off),
        drag = dragged?.let { remember { ValueDragState(scope = scope, initialDragged = it) } },
    )
}

@Composable
private fun Volume(percent: Int, isOn: Boolean, dragged: Float? = null) {
    val scope = rememberCoroutineScope()
    Slab(
        icon = R.drawable.icon_volume,
        name = null,
        percent = percent,
        isOn = isOn,
        height = Sizes.volumeSlabHeight,
        valueStyle = TextStyles.headingS,
        description = R.string.sheet_volume_description,
        onChange = {},
        onChangeFinished = {},
        condition = CardCondition(),
        errorText = stringResource(R.string.sheet_error, "Speaker"),
        drag = dragged?.let { remember { ValueDragState(scope = scope, initialDragged = it) } },
    )
}

internal val coverSlab =
    entry(
        "coverSlab",
        "positions" to @Composable {
            SheetFrame {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                    Specimens(
                        "60% open" to @Composable {
                            CoverSlab(
                                position = 60,
                                onPositionChange = {},
                                condition = CardCondition(),
                            )
                        },
                    )
                    Specimens(
                        "closed" to @Composable {
                            CoverSlab(
                                position = 0,
                                onPositionChange = {},
                                condition = CardCondition(),
                            )
                        },
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                    Specimens(
                        "open" to @Composable {
                            CoverSlab(
                                position = 100,
                                onPositionChange = {},
                                condition = CardCondition(),
                            )
                        },
                    )
                    Specimens(
                        "10% open" to @Composable {
                            CoverSlab(
                                position = 10,
                                onPositionChange = {},
                                condition = CardCondition(),
                            )
                        },
                    )
                }
            }
        },
        STATES to @Composable {
            SheetFrame {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                    Specimens(
                        "dragging · 30%" to @Composable {
                            CoverSlab(
                                position = 60,
                                onPositionChange = {},
                                condition = CardCondition(),
                                dragged = 0.3f,
                            )
                        },
                    )
                    Specimens(
                        DISABLED to @Composable {
                            CoverSlab(
                                position = 60,
                                onPositionChange = {},
                                condition = CardCondition(isDisabled = true),
                            )
                        },
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                    Specimens(
                        "pending · to 30%" to @Composable {
                            CoverSlab(
                                position = 30,
                                onPositionChange = {},
                                condition = CardCondition(isPending = true),
                            )
                        },
                    )
                    Specimens(
                        ERROR to @Composable {
                            CoverSlab(
                                position = 60,
                                onPositionChange = {},
                                condition = CardCondition(isError = true),
                            )
                        },
                    )
                }
            }
        },
    )

internal val swatch =
    entry(
        "swatch",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "whites · Warm selected" to @Composable {
                        SwatchRow {
                            Swatches(
                                listOf(
                                    "Candle" to FixedColours.whiteCandle,
                                    "Warm" to FixedColours.whiteWarm,
                                    "Soft" to FixedColours.whiteSoft,
                                    "Neutral" to FixedColours.whiteNeutral,
                                    "Daylight" to FixedColours.whiteDaylight,
                                ),
                                selected = 1,
                            )
                        }
                    },
                    "colours · none selected" to @Composable {
                        SwatchRow {
                            Swatches(
                                listOf(
                                    "Red" to FixedColours.colourRed,
                                    "Yellow" to FixedColours.colourYellow,
                                    "Green" to FixedColours.colourGreen,
                                    "Blue" to FixedColours.colourBlue,
                                    "Violet" to FixedColours.colourViolet,
                                ),
                                selected = null,
                            )
                        }
                    },
                    "pressed · disabled" to @Composable {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                            PressedHost {
                                Swatch(
                                    colour = FixedColours.whiteSoft,
                                    name = "Soft",
                                    isSelected = false,
                                    onChoose = {},
                                )
                            }
                            Swatch(
                                colour = FixedColours.whiteSoft,
                                name = "Soft",
                                isSelected = true,
                                onChoose = {},
                                isEnabled = false,
                            )
                        }
                    },
                )
            }
        },
    )

@Composable
private fun Swatches(swatches: List<Pair<String, Color>>, selected: Int?) {
    swatches.forEachIndexed { index, (name, colour) ->
        Swatch(
            colour = colour,
            name = name,
            isSelected = index == selected,
            onChoose = {},
        )
    }
}

internal val stepTile =
    entry(
        "stepTile",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "rest" to @Composable { Steps(coolerEnabled = true, warmerEnabled = true) },
                    "at the upper limit" to @Composable { Steps(coolerEnabled = true, warmerEnabled = false) },
                    PRESSED_STATE to @Composable { PressedHost { Steps(coolerEnabled = true, warmerEnabled = true) } },
                    DISABLED to @Composable { NotConnectedHost { Steps(coolerEnabled = true, warmerEnabled = true) } },
                )
            }
        },
    )

@Composable
private fun Steps(coolerEnabled: Boolean, warmerEnabled: Boolean) {
    TileGrid(columns = listOf(2, 1), gap = Spacing.cardGap) {
        StepTile(
            text = "Cooler",
            icon = R.drawable.icon_cooler,
            onTap = {},
            isEnabled = coolerEnabled,
            description = null,
        )
        StepTile(
            text = "Warmer",
            icon = R.drawable.icon_warmer,
            onTap = {},
            isEnabled = warmerEnabled,
            description = null,
        )
    }
}

internal val modeTile =
    entry(
        "modeTile",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "Heat selected" to @Composable { Modes(selected = 0) },
                    "German names · Auto selected" to @Composable {
                        Modes(
                            selected = 2,
                            names = listOf("Heizen", "Kühlen", "Automatisch", "Aus"),
                        )
                    },
                    PRESSED_STATE to @Composable { PressedHost { Modes(selected = 0) } },
                    DISABLED to @Composable { NotConnectedHost { Modes(selected = 0) } },
                )
            }
        },
    )

@Composable
private fun Modes(selected: Int, names: List<String> = listOf("Heat", "Cool", "Auto", "Off")) {
    ModeTiles(
        modes = ClimateMode.entries,
        names = names,
        selected = ClimateMode.entries[selected],
        onChoose = {},
    )
}

internal val iconChoice =
    entry(
        "iconChoice",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "light · automatic selected" to @Composable {
                        IconChoice(
                            icons = lightIcons,
                            selected = lightIcons.first(),
                            onChoose = {},
                        )
                    },
                    "light · floor lamp selected" to @Composable {
                        IconChoice(
                            icons = lightIcons,
                            selected = R.drawable.icon_light_floor,
                            onChoose = {},
                        )
                    },
                    "scene · two rows" to @Composable {
                        IconChoice(
                            icons = sceneIcons,
                            selected = R.drawable.icon_scene_movie,
                            onChoose = {},
                        )
                    },
                    PRESSED_STATE to @Composable {
                        PressedHost {
                            IconChoice(
                                icons = coverIcons,
                                selected = R.drawable.icon_blind,
                                onChoose = {},
                            )
                        }
                    },
                )
            }
        },
    )

internal val lightIcons =
    listOf(
        R.drawable.icon_light_ceiling,
        R.drawable.icon_light_floor,
        R.drawable.icon_light_desk,
        R.drawable.icon_light_table,
        R.drawable.icon_light_wall,
        R.drawable.icon_light_bulb,
        R.drawable.icon_light_strip,
    )

private val sceneIcons =
    listOf(
        R.drawable.icon_scene,
        R.drawable.icon_scene_movie,
        R.drawable.icon_scene_night,
        R.drawable.icon_scene_morning,
        R.drawable.icon_scene_evening,
        R.drawable.icon_scene_dinner,
        R.drawable.icon_scene_relax,
        R.drawable.icon_scene_reading,
        R.drawable.icon_scene_music,
        R.drawable.icon_scene_off,
        R.drawable.icon_scene_leave,
        R.drawable.icon_scene_arrive,
        R.drawable.icon_scene_bath,
        R.drawable.icon_scene_coffee,
        R.drawable.icon_scene_sleep,
    )

private val coverIcons =
    listOf(
        R.drawable.icon_blind,
        R.drawable.icon_curtain,
        R.drawable.icon_garage,
        R.drawable.icon_gate,
    )

internal val sizeChoice =
    entry(
        "sizeChoice",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "three sizes · Wide selected" to @Composable {
                        SizeChoice(
                            sizes = CardSize.entries,
                            selected = CardSize.Wide,
                            onChoose = {},
                        )
                    },
                    "two sizes · Small selected" to @Composable {
                        SizeChoice(
                            sizes = listOf(CardSize.Small, CardSize.Wide),
                            selected = CardSize.Small,
                            onChoose = {},
                        )
                    },
                    PRESSED_STATE to @Composable {
                        PressedHost {
                            SizeChoice(
                                sizes = CardSize.entries,
                                selected = CardSize.Large,
                                onChoose = {},
                            )
                        }
                    },
                )
            }
        },
    )

internal val backdropChoice =
    entry(
        "backdropChoice",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "Home · Automatic selected" to @Composable {
                        BackdropChoice(
                            seed = Seed.Home,
                            isHome = true,
                            areaPicture = null,
                            chosenImage = null,
                            selected = BackdropOrigin.Generated,
                            onChoose = {},
                        )
                    },
                    "room · From Home Assistant selected" to @Composable {
                        BackdropChoice(
                            seed = sage,
                            isHome = false,
                            areaPicture = sampleStill(),
                            chosenImage = null,
                            selected = BackdropOrigin.HomeAssistant,
                            onChoose = {},
                        )
                    },
                    "room · your image selected" to @Composable {
                        BackdropChoice(
                            seed = sage,
                            isHome = false,
                            areaPicture = sampleStill(),
                            chosenImage = sampleImage(),
                            selected = BackdropOrigin.Chosen,
                            onChoose = {},
                        )
                    },
                    "room without area picture · pressed" to @Composable {
                        PressedHost {
                            BackdropChoice(
                                seed = sage,
                                isHome = false,
                                areaPicture = null,
                                chosenImage = null,
                                selected = BackdropOrigin.Generated,
                                onChoose = {},
                            )
                        }
                    },
                )
            }
        },
    )

internal val sage = Seed(hue = 105f, chroma = Seed.Home.chroma)

internal val accentChoice =
    entry(
        "accentChoice",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "Lamp selected" to @Composable {
                        InAccent(Accent.Lamp) { AccentChoice(selected = Accent.Lamp, onChoose = {}) }
                    },
                    "Graphite selected" to @Composable {
                        InAccent(Accent.Graphite) { AccentChoice(selected = Accent.Graphite, onChoose = {}) }
                    },
                )
            }
        },
    )
