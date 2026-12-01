package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.ProgressLine
import io.github.hazymorning.zuhause.design.component.ResetRow
import io.github.hazymorning.zuhause.design.component.ResultRow
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.ServerRow
import io.github.hazymorning.zuhause.design.component.ToggleRow
import io.github.hazymorning.zuhause.design.component.UpdateRow
import io.github.hazymorning.zuhause.design.component.ValueRow

internal val sectionHeading =
    entry(
        "sectionHeading",
        STATES to @Composable {
            Specimens(
                "plain" to @Composable { SectionHeading(text = "Favourites") },
                "with link" to @Composable {
                    SectionHeading(text = "Rooms", link = "All rooms")
                },
                "pending" to @Composable { SectionHeading(text = "Looking for Home Assistant", isPending = true) },
                FORTY_TWO to @Composable { SectionHeading(text = LONG_NAME_GERMAN, isName = true) },
                "fixed copy wraps" to @Composable { SectionHeading(text = "No Home Assistant found on this network") },
            )
        },
    )

internal val valueRow =
    entry(
        "valueRow",
        STATES to @Composable {
            Specimens(
                "settings" to @Composable {
                    Column {
                        ValueRow(name = "Home", value = "Maple House")
                        ValueRow(name = "Address", value = "homeassistant.local:8123 · at home", hasDivider = true)
                        ValueRow(name = "Connection", value = "Connected", hasDivider = true)
                    }
                },
                "opens · pressed" to @Composable { PressedHost { ValueRow(name = "Room", value = ROOM, onTap = {}) } },
                "room picker" to @Composable {
                    Column {
                        ValueRow(name = KITCHEN, onTap = {}, isChoice = true)
                        ValueRow(name = ROOM, onTap = {}, isSelected = true, hasDivider = true, isChoice = true)
                        ValueRow(
                            name = "New room",
                            onTap = {},
                            leadingIcon = R.drawable.icon_add,
                            hasDivider = true,
                            isChoice = true,
                        )
                    }
                },
                FORTY_TWO to @Composable {
                    ValueRow(
                        name = LONG_NAME_GERMAN,
                        value = LONG_NAME_ENGLISH,
                        onTap = {},
                    )
                },
            )
        },
    )

internal val toggleRow =
    entry(
        "toggleRow",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "off" to @Composable {
                        ToggleRow(
                            name = PIN,
                            subLine = "Stays on Home ahead of the others",
                            isOn = false,
                            onToggle = {},
                        )
                    },
                    "on" to @Composable {
                        ToggleRow(
                            name = PIN,
                            subLine = "Stays on Home ahead of the others",
                            isOn = true,
                            onToggle = {},
                        )
                    },
                    "pressed · off" to @Composable {
                        PressedHost {
                            ToggleRow(
                                name = PIN,
                                subLine = null,
                                isOn = false,
                                onToggle = {},
                            )
                        }
                    },
                    "pressed · on" to @Composable {
                        PressedHost {
                            ToggleRow(
                                name = PIN,
                                subLine = null,
                                isOn = true,
                                onToggle = {},
                            )
                        }
                    },
                    DISABLED to @Composable {
                        NotConnectedHost {
                            ToggleRow(
                                name = "Floor Lamp",
                                subLine = "On · 60%",
                                isOn = true,
                                onToggle = {},
                                icon = R.drawable.icon_light_floor,
                            )
                            ToggleRow(name = PIN, subLine = null, isOn = false, onToggle = {})
                        }
                    },
                    "included light · unavailable" to @Composable {
                        ToggleRow(
                            name = "Spot 3",
                            subLine = "Not reachable",
                            isOn = false,
                            onToggle = {},
                            icon = R.drawable.icon_light_bulb,
                            isUnavailable = true,
                        )
                    },
                    FORTY_TWO to @Composable {
                        ToggleRow(
                            name = LONG_NAME_GERMAN,
                            subLine = "On · 60%",
                            isOn = true,
                            onToggle = {},
                            icon = R.drawable.icon_light_ceiling,
                        )
                    },
                )
            }
        },
    )

internal val serverRow =
    entry(
        "serverRow",
        STATES to @Composable {
            Specimens(
                "selected" to @Composable {
                    ServerRow(
                        homeName = "Maple House",
                        address = ADDRESS,
                        isSelected = true,
                        onSelect = {},
                    )
                },
                "not selected" to @Composable {
                    ServerRow(
                        homeName = "Haus Berger",
                        address = "192.168.1.20:8123",
                        isSelected = false,
                        onSelect = {},
                    )
                },
                PRESSED_STATE to @Composable {
                    PressedHost {
                        ServerRow(
                            homeName = "Haus Berger",
                            address = "192.168.1.20:8123",
                            isSelected = false,
                            onSelect = {},
                        )
                    }
                },
                FORTY_TWO to @Composable {
                    ServerRow(
                        homeName = LONG_NAME_GERMAN,
                        address = "very-long-host-name.example.org:8123",
                        isSelected = true,
                        onSelect = {},
                    )
                },
            )
        },
    )

internal val resultRow =
    entry(
        "resultRow",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "add" to @Composable {
                        ResultRow(
                            icon = R.drawable.icon_outlet,
                            name = "Coffee Machine",
                            lead = "Kitchen",
                            value = "Off",
                            isAdded = false,
                            onAdd = {},
                        )
                    },
                    "added" to @Composable {
                        ResultRow(
                            icon = R.drawable.icon_outlet,
                            name = "Coffee Machine",
                            lead = "Kitchen",
                            value = "Off",
                            isAdded = true,
                            onAdd = {},
                        )
                    },
                    "auxiliary" to @Composable {
                        ResultRow(
                            icon = R.drawable.icon_power,
                            name = "Washer Power",
                            lead = "Not shown automatically",
                            value = "Power",
                            isAdded = false,
                            onAdd = {},
                            hasDivider = true,
                        )
                    },
                    FORTY_TWO to @Composable {
                        ResultRow(
                            icon = R.drawable.icon_light_ceiling,
                            name = LONG_NAME_GERMAN,
                            lead = "Kinderzimmer",
                            value = "Aus",
                            isAdded = false,
                            onAdd = {},
                        )
                    },
                )
            }
        },
    )

internal val resetRow =
    entry(
        "resetRow",
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "changes" to @Composable {
                        ResetRow(
                            name = "Home",
                            summary = "3 changes: order, names",
                            isEnabled = true,
                            onReset = {},
                        )
                    },
                    "no changes" to @Composable {
                        ResetRow(
                            name = ROOM,
                            summary = "No changes",
                            isEnabled = false,
                            onReset = {},
                        )
                    },
                    FORTY_TWO to @Composable {
                        ResetRow(
                            name = LONG_NAME_GERMAN,
                            summary = "12 Änderungen: Reihenfolge, Größen, Namen, Symbole, Bilder",
                            isEnabled = true,
                            onReset = {},
                        )
                    },
                )
            }
        },
    )

internal val progressLine =
    entry(
        "progressLine",
        STATES to @Composable {
            Specimens(
                "start" to @Composable { ProgressLine(fraction = 0f, text = "0 of 18 MB") },
                "under way" to @Composable { ProgressLine(fraction = 0.23f, text = "4.2 of 18 MB") },
                "done" to @Composable { ProgressLine(fraction = 1f, text = "18 of 18 MB") },
            )
        },
    )

internal val updateRow =
    entry(
        "updateRow",
        "phases" to @Composable {
            Specimens(
                "up to date" to @Composable { UpdateRow(text = "Up to date") },
                "available" to @Composable { UpdateRow(text = "0.3.0 is available · 9 MB", action = "Download") },
                "downloading" to @Composable {
                    UpdateRow(
                        text = "Downloading 0.3.0",
                        progress = 0.46f,
                        progressText = "4.2 of 9 MB",
                    )
                },
                "ready · silent" to @Composable {
                    UpdateRow(
                        text = "0.3.0 installs when you leave the app",
                        note = "Zuhause closes to install it",
                        action = "Update now",
                    )
                },
                "ready · needs allow" to @Composable {
                    UpdateRow(
                        text = "0.3.0 is ready. Zuhause needs your permission to install updates",
                        action = "Allow",
                    )
                },
                "ready · system dialog" to @Composable { UpdateRow(text = "0.3.0 is ready", action = "Install") },
                "installed" to @Composable { UpdateRow(text = "Updated to 0.3.0") },
            )
        },
        "failures" to @Composable {
            Specimens(
                "unreachable" to @Composable { UpdateRow(text = "Could not check for updates", isFailed = true) },
                "damaged" to @Composable {
                    UpdateRow(text = "The download was damaged and was removed", isFailed = true)
                },
                "foreign" to @Composable {
                    UpdateRow(
                        text = "This update is not from the usual source and was not installed",
                        isFailed = true,
                    )
                },
                "install failed" to @Composable {
                    UpdateRow(text = "The update could not be installed", isFailed = true)
                },
                "blocked" to @Composable { UpdateRow(text = "Android blocked this update", isFailed = true) },
            )
        },
    )
