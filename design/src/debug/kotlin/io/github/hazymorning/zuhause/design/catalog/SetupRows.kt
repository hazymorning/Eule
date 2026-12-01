package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.CleartextLine
import io.github.hazymorning.zuhause.design.component.FirstLoadStep
import io.github.hazymorning.zuhause.design.component.ProposedRoomRow

internal val proposedRoomRow =
    entry(
        "proposedRoomRow",
        STATES to @Composable {
            Specimens(
                // One language on the page (components 9): the grown instance's German names.
                "rooms" to @Composable {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                        ProposedRoomRow(name = "Bad", devices = "3 Geräte: Spiegellicht, Lüfter und 1 weiteres")
                        ProposedRoomRow(name = "Küche", devices = "6 Geräte: Deckenlampe, Stehlampe und 4 weitere")
                        ProposedRoomRow(name = "Weitere", devices = "23 Geräte, die in keinen Raum passen")
                    }
                },
                "one device, two devices" to @Composable {
                    Column(verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                        ProposedRoomRow(name = "Wohnzimmer", devices = "1 Gerät: Deckenlampe")
                        ProposedRoomRow(name = "Flur", devices = "2 Geräte: Deckenlampe und Leselampe")
                    }
                },
                FORTY_TWO to @Composable {
                    ProposedRoomRow(
                        name = LONG_NAME_GERMAN,
                        devices = "12 Geräte: $LONG_NAME_GERMAN, Stehlampe und 10 weitere",
                    )
                },
            )
        },
    )

internal val firstLoadStep =
    entry(
        "firstLoadStep",
        STATES to @Composable {
            Specimens(
                "first step current" to @Composable { Steps(done = 0) },
                "second step current" to @Composable { Steps(done = 1) },
                "all done" to @Composable { Steps(done = FIRST_LOAD_STEPS.size) },
                FORTY_TWO to @Composable {
                    FirstLoadStep(text = "Reading $LONG_NAME_GERMAN", isDone = false, isCurrent = true)
                },
            )
        },
    )

// The three steps of the first load, [done] of them done and the next one current.
@Composable
private fun Steps(done: Int) {
    Column {
        FIRST_LOAD_STEPS.forEachIndexed { index, text ->
            FirstLoadStep(text = text, isDone = index < done, isCurrent = index == done)
        }
    }
}

private val FIRST_LOAD_STEPS = listOf("Reading rooms", "Reading devices", "Arranging Home")

internal val cleartextLine =
    entry(
        "cleartextLine",
        STATES to @Composable {
            Specimens(
                "English" to @Composable { CleartextLine(text = "Unencrypted. Allowed on your home network only.") },
                "German" to @Composable { CleartextLine(text = "Unverschlüsselt. Nur in deinem Heimnetz erlaubt.") },
            )
        },
    )
