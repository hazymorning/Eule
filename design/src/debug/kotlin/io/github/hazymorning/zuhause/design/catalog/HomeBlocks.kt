package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.ConnectionNotice
import io.github.hazymorning.zuhause.design.component.FirstStartHint
import io.github.hazymorning.zuhause.design.component.HomeEmpty
import io.github.hazymorning.zuhause.design.component.RoomEmpty
import io.github.hazymorning.zuhause.design.component.TopBar
import java.time.LocalTime

internal val firstStartHint =
    pagedEntry(
        name = "firstStartHint",
        states = listOf(LabelledState("rest") { FirstStartHint(onDismiss = {}, onEdit = {}) }),
        perPage = 1,
    )

internal val topBar =
    pagedEntry(
        name = "topBar",
        states =
        listOf(
            LabelledState("at the top") { Bar(isFilled = false) },
            LabelledState("content under it") { Bar(isFilled = true) },
            LabelledState("reconnecting") { Bar(isFilled = false, connection = ConnectionNotice.Reconnecting) },
            LabelledState("not reachable, content under it") {
                Bar(isFilled = true, connection = ConnectionNotice.Unreachable(asOf = LocalTime.of(18, 32)))
            },
            LabelledState("Home scrolled, offline: no back") {
                Bar(
                    isFilled = true,
                    connection = ConnectionNotice.Offline(asOf = LocalTime.of(18, 32)),
                    hasBack = false,
                )
            },
        ),
        perPage = 5,
    )

// A bar over a strip of the room it belongs to, so its fill shows against the backdrop.
@Composable
private fun Bar(isFilled: Boolean, connection: ConnectionNotice? = null, hasBack: Boolean = true) {
    InRoom { _ ->
        Box(Modifier.height(Sizes.cardHeightSmall)) {
            TopBar(onBack = {}.takeIf { hasBack }, connection = connection, isFilled = isFilled)
        }
    }
}

internal val emptyState =
    pagedEntry(
        name = "emptyState",
        states =
        listOf(
            LabelledState("Home") { Empty { HomeEmpty(onAddCard = {}) } },
            LabelledState("room") { Empty { RoomEmpty(onAddCard = {}) } },
        ),
        perPage = 2,
    )

@Composable
private fun Empty(content: @Composable () -> Unit) {
    Column(Modifier.fullBleed()) {
        Spacer(Modifier.height(Spacing.s24))
        content()
        Spacer(Modifier.height(Spacing.s10))
    }
}
