package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.component.ErrorLine
import io.github.hazymorning.zuhause.design.component.IconButton
import io.github.hazymorning.zuhause.design.component.MainButton
import io.github.hazymorning.zuhause.design.component.QuietButton
import io.github.hazymorning.zuhause.design.component.TextLink

internal val mainButton =
    entry(
        "mainButton",
        STATES to @Composable {
            Specimens(
                "rest" to @Composable { MainButton(text = "Done", onTap = {}) },
                "rest · large · full width" to
                    @Composable {
                        MainButton(
                            text = "Connect to Maple House",
                            onTap = {},
                            isLarge = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                PRESSED_STATE to @Composable { PressedMainButton() },
                DISABLED to @Composable {
                    MainButton(
                        text = "Create",
                        onTap = {},
                        isEnabled = false,
                        modifier = Modifier.fillMaxWidth(),
                    )
                },
                "pending · large" to
                    @Composable {
                        MainButton(
                            text = "Connect to Maple House",
                            onTap = {},
                            isLarge = true,
                            isPending = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                "icon" to @Composable { MainButton(text = "Download", onTap = {}, icon = R.drawable.icon_update) },
                "42 characters · large" to
                    @Composable {
                        MainButton(
                            text = "Connect to $LONG_NAME_GERMAN",
                            onTap = {},
                            isLarge = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
            )
        },
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "rest · full width" to @Composable {
                        MainButton(
                            text = "Unlock",
                            onTap = {},
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    DISABLED to @Composable {
                        MainButton(
                            text = "Unlock",
                            onTap = {},
                            isEnabled = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                )
            }
        },
    )

internal val quietButton =
    entry(
        "quietButton",
        "onBackdrop" to @Composable {
            Specimens(
                "rest" to @Composable { QuietButton(text = "Open room", onTap = {}) },
                PRESSED_STATE to @Composable { PressedQuietButton() },
                DISABLED to @Composable {
                    QuietButton(
                        text = "Reset room",
                        onTap = {},
                        icon = R.drawable.icon_reset,
                        isEnabled = false,
                    )
                },
                "pending · large" to @Composable {
                    QuietButton(
                        text = "Open sign-in again",
                        onTap = {},
                        isLarge = true,
                        isPending = true,
                    )
                },
                "large · full width · icon" to
                    @Composable {
                        QuietButton(
                            text = "Sign out",
                            onTap = {},
                            isLarge = true,
                            icon = R.drawable.icon_sign_out,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                "text only" to @Composable { QuietButton(text = "Enter an address", onTap = {}, fill = false) },
                "text only · disabled" to @Composable {
                    QuietButton(
                        text = "Skip",
                        onTap = {},
                        fill = false,
                        isEnabled = false,
                    )
                },
            )
        },
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "rest · full width" to @Composable {
                        QuietButton(
                            text = "Hide weather",
                            onTap = {},
                            modifier = Modifier.fillMaxWidth(),
                        )
                    },
                    "icon" to @Composable {
                        QuietButton(
                            text = "Choose image",
                            onTap = {},
                            icon = R.drawable.icon_choose_image,
                        )
                    },
                    DISABLED to @Composable {
                        QuietButton(
                            text = "Reset card",
                            onTap = {},
                            icon = R.drawable.icon_reset,
                            isEnabled = false,
                        )
                    },
                    "text only" to @Composable { QuietButton(text = "Cancel", onTap = {}, fill = false) },
                )
            }
        },
    )

internal val iconButton =
    entry(
        "iconButton",
        STATES to @Composable {
            Specimens(
                "with disc · back" to @Composable {
                    IconButton(
                        icon = R.drawable.icon_back,
                        description = "Back",
                        onTap = {},
                        hasDisc = true,
                    )
                },
                "no disc · undo" to @Composable {
                    IconButton(
                        icon = R.drawable.icon_undo,
                        description = "Undo",
                        onTap = {},
                    )
                },
                "disabled · undo" to @Composable {
                    IconButton(
                        icon = R.drawable.icon_undo,
                        description = "Undo",
                        onTap = {},
                        isEnabled = false,
                    )
                },
                PRESSED_STATE to @Composable {
                    PressedHost {
                        IconButton(icon = R.drawable.icon_back, description = "Back", onTap = {}, hasDisc = true)
                    }
                },
            )
        },
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "with disc · close" to @Composable {
                        IconButton(
                            icon = R.drawable.icon_close,
                            description = "Close",
                            onTap = {},
                            hasDisc = true,
                        )
                    },
                )
            }
        },
    )

internal val textLink =
    entry(
        "textLink",
        STATES to @Composable {
            Specimens(
                "chevron" to @Composable { TextLink(text = "All rooms", onTap = {}) },
                "leading icon" to @Composable {
                    TextLink(
                        text = "New room",
                        onTap = {},
                        leadingIcon = R.drawable.icon_add,
                    )
                },
                "undo" to @Composable { TextLink(text = "Undo", onTap = {}, leadingIcon = R.drawable.icon_undo) },
                PRESSED_STATE to @Composable { PressedHost { TextLink(text = "All rooms", onTap = {}) } },
            )
        },
    )

internal val errorLine =
    entry(
        "errorLine",
        STATES to @Composable {
            Specimens(
                "one line" to @Composable { ErrorLine(text = "Nothing answers at this address.") },
                "three lines" to
                    @Composable {
                        ErrorLine(
                            text = "The update is not from the usual source. $LONG_NAME_ENGLISH, $LONG_NAME_GERMAN.",
                        )
                    },
            )
        },
    )

@Composable
private fun PressedMainButton() {
    PressedHost { MainButton(text = "Done", onTap = {}) }
}

@Composable
private fun PressedQuietButton() {
    PressedHost { QuietButton(text = "Open room", onTap = {}) }
}
