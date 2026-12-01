package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.component.Field
import io.github.hazymorning.zuhause.design.component.RoomNameField
import io.github.hazymorning.zuhause.design.component.SearchField

internal val field =
    entry(
        "field",
        "onBackdrop" to @Composable {
            Specimens(
                "empty" to @Composable {
                    Field(
                        state = rememberTextFieldState(),
                        placeholder = ADDRESS,
                    )
                },
                "typed" to @Composable {
                    Field(
                        state = rememberTextFieldState("192.168.1.20:8123"),
                        placeholder = ADDRESS,
                        isAddress = true,
                    )
                },
                "long address, unfocused" to @Composable {
                    Field(
                        state = rememberTextFieldState("homeassistant-wohnzimmer.fritz.box.local:8123"),
                        placeholder = ADDRESS,
                        isAddress = true,
                    )
                },
                ERROR to @Composable {
                    Field(
                        state = rememberTextFieldState("maple.example"),
                        placeholder = ADDRESS,
                        error = "Nothing answers at this address.",
                    )
                },
                "room name" to @Composable { RoomNameField(state = rememberTextFieldState(ROOM), placeholder = ROOM) },
                "room name · 42 characters" to @Composable {
                    RoomNameField(
                        state = rememberTextFieldState(LONG_NAME_GERMAN),
                        placeholder = ROOM,
                    )
                },
            )
        },
        IN_SHEET to @Composable {
            SheetFrame {
                Specimens(
                    "focused first" to @Composable {
                        Field(
                            state = rememberTextFieldState("Reading"),
                            placeholder = "Name",
                            isFocusedFirst = true,
                        )
                    },
                    "stored name · 42 characters" to @Composable {
                        Field(state = rememberTextFieldState(LONG_NAME_GERMAN), placeholder = "")
                    },
                    "secret" to @Composable {
                        Field(
                            state = rememberTextFieldState("1234"),
                            placeholder = "Code",
                            isSecret = true,
                        )
                    },
                    "search · empty" to @Composable {
                        SearchField(
                            state = rememberTextFieldState(),
                            placeholder = "Search",
                        )
                    },
                    "search · typed" to @Composable {
                        SearchField(
                            state = rememberTextFieldState("Küche"),
                            placeholder = "Search",
                        )
                    },
                )
            }
        },
    )
