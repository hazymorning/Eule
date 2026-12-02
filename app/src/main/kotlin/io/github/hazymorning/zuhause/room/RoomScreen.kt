package io.github.hazymorning.zuhause.room

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.card.fractionOf
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.RoomHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.room.RoomHero
import io.github.hazymorning.zuhause.design.room.RoomLightCard
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.Command

/**
 * A room: the hero with its picture or tone, the light card of all its lights, then its cards in sections. Once the
 * hero has scrolled under the header, the header shows the room's name and light switch. [contentPadding] keeps the
 * last cards clear of what floats at the bottom.
 */
@Composable
fun RoomScreen(
    state: RoomUiState,
    onBack: () -> Unit,
    onSend: SendCommand,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val room = state.summary
    val name = roomName(room)
    val list = rememberLazyListState()
    val header = remember { mutableIntStateOf(0) }
    val isRevealed by remember {
        derivedStateOf {
            val hero = list.layoutInfo.visibleItemsInfo.firstOrNull()
            hero == null || hero.key != HERO || hero.offset + hero.size <= header.intValue
        }
    }
    Box(
        modifier
            .roomBounds(room.id)
            .fillMaxSize()
            .background(Zuhause.colours.canvas)
            .semantics { paneTitle = name },
    ) {
        LazyColumn(
            state = list,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = contentPadding.calculateBottomPadding() + Spacing.section),
        ) {
            item(key = HERO) {
                RoomHero(
                    name = name,
                    tone = room.tone,
                    onBack = onBack,
                    picture = rememberRoomPicture(room),
                    floor = room.floor,
                    climate = roomLine(room, withHumidity = true).ifEmpty { null },
                )
            }
            if (room.dimmableLights.isNotEmpty()) item(key = LIGHT) { LightCard(room, onSend) }
            if (state.sections.isEmpty()) item(key = EMPTY) { Empty() }
            state.sections.forEach { section(it, onSend) }
        }
        RoomHeader(
            name = name,
            onBack = onBack,
            isRevealed = isRevealed,
            light = roomLight(room, onSend),
            modifier = Modifier.onSizeChanged { header.intValue = it.height },
        )
    }
}

@Composable
private fun LightCard(room: RoomSummary, onSend: SendCommand) {
    val brightness = room.brightness ?: 0
    val last = remember(room.id) { mutableIntStateOf(brightness) }
    RoomLightCard(
        count = lightsLine(room),
        isAnyOn = room.isLightOn,
        onAllOff = { onSend(Command.TurnOff(room.lights), room.subjects, true) },
        level =
        CardLevel(
            value = fractionOf(brightness),
            valueText = Formats.percentage(brightness, LocalConfiguration.current.locales[0]),
            onChange = { fraction ->
                last.intValue = percentOf(fraction)
                onSend(room.brightness(last.intValue), room.subjects, false)
            },
            onChangeFinished = { onSend(room.brightness(last.intValue), room.subjects, true) },
        ),
        modifier = Modifier.padding(start = Spacing.page, end = Spacing.page, top = Spacing.card),
    )
}

private fun LazyListScope.section(section: RoomSection, onSend: SendCommand) {
    item(key = section.kind.name) {
        SectionHeader(
            title = stringResource(section.kind.title),
            modifier =
            Modifier.padding(
                start = Spacing.page,
                end = Spacing.page,
                top = Spacing.section,
                bottom = Spacing.sectionHeader,
            ),
        )
    }
    item(key = "${section.kind.name}/cards") {
        val cards = section.cards
        val grid = Modifier.padding(horizontal = Spacing.page)
        val card: @Composable (Int, Modifier) -> Unit = { index, modifier ->
            val shown = cards[index]
            Card(
                card = shown,
                onSend = { command, isUse -> onSend(command, shown.subjects, isUse) },
                modifier = modifier,
            )
        }
        // A speaker or TV takes the full width.
        if (section.kind == SectionKind.Media) {
            CardGrid(count = cards.size, modifier = grid, columns = 1, item = card)
        } else {
            CardGrid(count = cards.size, modifier = grid, item = card)
        }
    }
}

@Composable
private fun Empty() {
    MessageState(
        glyph = Glyph.Home,
        title = stringResource(R.string.room_empty_title),
        message = stringResource(R.string.room_empty_message),
    )
}

@get:StringRes
private val SectionKind.title: Int
    get() =
        when (this) {
            SectionKind.Lighting -> R.string.room_section_lighting
            SectionKind.Media -> R.string.room_section_media
            SectionKind.ClimateAndShading -> R.string.room_section_climate
            SectionKind.Scenes -> R.string.room_section_scenes
            SectionKind.SecurityAndSensors -> R.string.room_section_security
            SectionKind.Other -> R.string.room_section_other
        }

private const val HERO = "hero"
private const val LIGHT = "light"
private const val EMPTY = "empty"
