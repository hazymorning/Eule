package io.github.hazymorning.zuhause.search

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.card.cardUiState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.home.roomSummaries
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.room.RoomSummary
import java.text.Normalizer

/**
 * What a search found in the home: the rooms whose name holds every word typed, then room by room, in Home's order,
 * the cards of devices and scenes whose name or room does; [more] counts the cards past the most a search lists.
 */
data class SearchUiState(
    val rooms: List<RoomSummary> = emptyList(),
    val groups: List<SearchGroup> = emptyList(),
    val more: Int = 0,
) {
    val isEmpty: Boolean get() = rooms.isEmpty() && groups.isEmpty()
}

/**
 * What [query] finds among the rooms and cards Home shows, live with their states. Case and accents do not count, so
 * "kuche" finds the Küche; [moreName] is the name the room of the devices without one goes by.
 */
fun searchUiState(state: AppState, query: String, moreName: String): SearchUiState {
    val words = query.folded().split(whitespace).filter { it.isNotEmpty() }
    val home = state.home
    val layout = state.layout
    if (words.isEmpty() || home == null || layout == null) return SearchUiState()
    val matches = { text: String -> text.folded().let { folded -> words.all { it in folded } } }
    val rooms = layout.shownRooms()
    val summaries = state.roomSummaries(rooms, home)
    val found =
        rooms.zip(summaries).mapNotNull { (layoutRoom, summary) ->
            val name = summary.name ?: moreName
            val cards =
                layoutRoom
                    .shownCards()
                    .map { cardUiState(it, home, roomName = summary.name) }
                    .filter { matches("${it.name} $name") }
            SearchGroup(summary, cards).takeIf { cards.isNotEmpty() }
        }
    return SearchUiState(
        rooms = summaries.filter { matches(it.name ?: moreName) },
        groups = found.capped(Counts.searchResults),
        more = (found.sumOf { it.cards.size } - Counts.searchResults).coerceAtLeast(0),
    )
}

/** The groups in order with at most [limit] cards in all: a group past the limit is cut short, the ones after it go. */
internal fun List<SearchGroup>.capped(limit: Int): List<SearchGroup> {
    var left = limit
    return mapNotNull { group ->
        val shown = group.cards.take(left)
        left -= shown.size
        group.copy(cards = shown).takeIf { shown.isNotEmpty() }
    }
}

// Lower case without accents.
private fun String.folded(): String = Normalizer.normalize(lowercase(), Normalizer.Form.NFD).replace(accents, "")

private val accents = Regex("\\p{Mn}+")
private val whitespace = Regex("\\s+")
