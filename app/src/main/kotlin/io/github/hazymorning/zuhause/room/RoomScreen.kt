package io.github.hazymorning.zuhause.room

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.backdrop.rememberBackdrop
import io.github.hazymorning.zuhause.card.CardRow
import io.github.hazymorning.zuhause.card.isOneColumn
import io.github.hazymorning.zuhause.card.rows
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.GroupHeading
import io.github.hazymorning.zuhause.design.component.RoomBackdrop
import io.github.hazymorning.zuhause.design.component.RoomEmpty
import io.github.hazymorning.zuhause.design.component.RoomHeader
import io.github.hazymorning.zuhause.design.component.RoomLightBar
import io.github.hazymorning.zuhause.design.component.TopBar
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.layout.GroupTopic
import io.github.hazymorning.zuhause.layout.LayoutKey

/**
 * A room (screens 3), on its own palette: the pinned top bar with back and the notice, the header with the room-light
 * bar, and the groups of cards. Its content fades in as the room transition opens it.
 */
@Composable
fun RoomScreen(state: RoomUiState, onBack: () -> Unit, onSend: SendCommand, modifier: Modifier = Modifier) {
    val room = state.summary
    val name = room.name ?: stringResource(R.string.room_more_name)
    val backdrop = rememberBackdrop(room.backdrop)
    AppTheme(backdrop = backdrop) {
        Box(modifier.fillMaxSize().semantics { paneTitle = name }) {
            val list = rememberLazyListState()
            val isScrolled by remember {
                derivedStateOf { list.firstVisibleItemIndex > 0 || list.firstVisibleItemScrollOffset > 0 }
            }
            if (backdrop is BackdropImage) {
                RoomBackdrop(image = backdrop, isTopBarFilled = { isScrolled }, scroll = { list.scrolled() })
            } else {
                GeneratedBackdrop()
            }
            val top = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + Sizes.topBarHeight
            val oneColumn = isOneColumn
            LazyColumn(Modifier.fillMaxSize().roomContent(), state = list, contentPadding = PaddingValues(top = top)) {
                item(key = HEADER) {
                    RoomHeader(
                        name = name,
                        temperature = room.temperature,
                        humidity = room.humidity,
                        hasImage = backdrop is BackdropImage,
                        content = room.light?.let { { LightBar(state = state, onSend = onSend) } },
                    )
                }
                if (state.isEmpty) item(key = EMPTY) { Empty() }
                state.groups.forEach { group(group = it, state = state, isOneColumn = oneColumn, onSend = onSend) }
                item(key = END) { End() }
            }
            TopBar(onBack = onBack, modifier = Modifier.roomContent(), connection = state.notice, isFilled = isScrolled)
        }
    }
}

@Composable
private fun LightBar(state: RoomUiState, onSend: SendCommand) {
    val room = state.summary
    val light = room.light ?: return
    val subjects = listOf(LayoutKey.Room(room.id))
    RoomLightBar(
        light = light,
        onToggle = { onSend(room.toggleLight, subjects, true) },
        onBrightnessChange = { onSend(room.brightness(it), subjects, false) },
        onBrightnessChangeFinished = { onSend(room.brightness(it), subjects, true) },
        onEdit = null,
        isPending = room.isLightPending,
        isError = room.isLightError,
        isDisabled = state.isDisabled,
    )
}

private fun LazyListScope.group(group: GroupUiState, state: RoomUiState, isOneColumn: Boolean, onSend: SendCommand) {
    item(key = group.key) {
        val heading = group.name ?: group.topic?.let { stringResource(topicName(it)) }
        if (heading == null) {
            Spacer(Modifier.height(Spacing.sectionGap))
        } else {
            GroupHeading(
                name = heading,
                isEditing = false,
                onRename = {},
                onPickUp = {},
                onMove = {},
                onDrop = {},
                onMoveUp = null,
                onMoveDown = null,
                modifier = Modifier.padding(horizontal = Spacing.screenMargin),
            )
        }
    }
    group.cards.rows(isOneColumn).forEachIndexed { index, row ->
        item(key = "${group.key}/$index") {
            CardRow(
                row = row,
                isDisabled = state.isDisabled,
                onSend = { card, command, isUse -> onSend(command, card.subjects, isUse) },
                modifier =
                Modifier
                    .padding(horizontal = Spacing.screenMargin)
                    .then(if (index == 0) Modifier else Modifier.padding(top = Spacing.cardGap)),
            )
        }
    }
}

@StringRes
private fun topicName(topic: GroupTopic): Int =
    when (topic) {
        GroupTopic.Light -> R.string.room_group_light
        GroupTopic.Scene -> R.string.room_group_scene
        GroupTopic.Climate -> R.string.room_group_climate
        GroupTopic.Cover -> R.string.room_group_cover
        GroupTopic.Media -> R.string.room_group_media
        GroupTopic.Other -> R.string.room_group_other
        GroupTopic.Safety -> R.string.room_group_safety
    }

// How far the header has scrolled, for the sharp top of an image backdrop; past the first item it is out of sight.
private fun LazyListState.scrolled(): Float =
    if (firstVisibleItemIndex == 0) firstVisibleItemScrollOffset.toFloat() else Float.MAX_VALUE

@Composable
private fun Empty() {
    Box(Modifier.padding(top = Spacing.s24)) { RoomEmpty(onAddCard = null) }
}

@Composable
private fun End() {
    Column {
        Spacer(Modifier.height(Spacing.listBottom))
        Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
    }
}

private const val HEADER = "header"
private const val EMPTY = "empty"
private const val END = "end"
