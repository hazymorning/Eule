package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * What a status part opens (components 7.11): [name] is the part's text ("4 lights on"); then, per
 * room in room order, the room's name and its concerned cards, live and operable, small, two to a
 * row (one from `TextStyles.scaleOneColumn`). Each card draws itself at the size it is given.
 */
@Composable
public fun StatusSheet(
    name: String,
    rooms: List<Pair<String, List<@Composable (CardSize) -> Unit>>>,
    modifier: Modifier = Modifier,
) {
    val columns = if (TextStyles.fontScale < TextStyles.scaleOneColumn) 2 else 1
    Column(modifier.fillMaxWidth()) {
        SheetHead(icon = null, name = name, subLine = null)
        rooms.forEachIndexed { index, (room, cards) ->
            if (index == 0) SectionHeading(text = room, isName = true) else SheetSection(text = room, isName = true)
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                cards.chunked(columns).forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.cardGap)) {
                        row.forEach { card -> Column(Modifier.weight(1f)) { card(CardSize.Small) } }
                        repeat(columns - row.size) { Column(Modifier.weight(1f)) {} }
                    }
                }
            }
        }
    }
}
