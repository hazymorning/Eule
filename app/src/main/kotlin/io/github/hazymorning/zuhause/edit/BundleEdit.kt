package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.change
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.haclient.BundleRole
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.PlayerBundle
import io.github.hazymorning.zuhause.haclient.bundleName
import io.github.hazymorning.zuhause.haclient.bundleOf
import io.github.hazymorning.zuhause.haclient.memberFor
import io.github.hazymorning.zuhause.haclient.membersFor
import io.github.hazymorning.zuhause.haclient.suggestedBundles
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.bundles
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.media.player
import io.github.hazymorning.zuhause.media.players

/**
 * A player's bundle on its page: [player] itself; the other players it can show as one with, those that look like the
 * same speaker first, then those in its room, its [members] among them; and each part that more than one member could
 * take ([roles]). [stored] is the bundle as the user made it, with members the home lacks now.
 */
internal data class BundleEditUiState(
    val player: PlayerUiState,
    val candidates: List<PlayerUiState>,
    val members: List<ControlId>,
    val roles: List<RoleChoice>,
    val stored: PlayerBundle?,
) {
    val main: ControlId get() = player.id
}

/** A part of a bundle that more than one of its [members] could take, and the one that takes it ([selected]). */
internal data class RoleChoice(val role: BundleRole, val members: List<PlayerUiState>, val selected: Int)

/** [main]'s bundle as its page shows it; null for a player that bundles with none, such as a group player. */
internal fun bundleEditUiState(state: AppState, main: ControlId): BundleEditUiState? {
    val home = state.home ?: return null
    val player = player(state, main)?.takeIf { !it.capabilities.isGroup } ?: return null
    val bundle = home.bundleOf(main)
    val members = bundle?.members.orEmpty()
    val twin = bundleName(player.name)
    val candidates =
        home.controls.values
            .filter { it.id != main && it.cardType == CardType.Media && !it.capabilities.isGroup }
            .filter { it.id in members || (!it.isAuxiliary && it.bundle.isEmpty()) }
            .mapNotNull { player(state, it.id) }
            .sortedWith(
                compareBy(
                    { twin.isEmpty() || bundleName(it.name) != twin },
                    { it.room != player.room },
                    { it.name.lowercase() },
                ),
            )
    val roles =
        bundle?.let { held ->
            BundleRole.entries.mapNotNull { role ->
                val able = home.membersFor(held, role).mapNotNull { id -> (candidates + player).find { it.id == id } }
                val taking = home.memberFor(held, role)
                RoleChoice(role, able, able.indexOfFirst { it.id == taking }).takeIf { able.size > 1 }
            }
        }
    return BundleEditUiState(
        player = player,
        candidates = candidates,
        members = members,
        roles = roles.orEmpty(),
        stored = state.changes.changes.bundles().find { it.main == main },
    )
}

/** A bundle as the bundles page lists it: its main player's name, and what provides its players. */
internal data class BundleSummary(val bundle: PlayerBundle, val name: String, val providers: List<String>) {
    val main: ControlId get() = bundle.main
    val count: Int get() = bundle.members.size
}

/**
 * The bundles page: the bundles to [suggested], each one speaker or TV that several integrations know; the user's
 * own [bundles] that hold; and the players in no bundle ([single]), speakers and TVs, by name.
 */
internal data class BundlesUiState(
    val suggested: List<BundleSummary> = emptyList(),
    val bundles: List<BundleSummary> = emptyList(),
    val single: List<PlayerUiState> = emptyList(),
)

internal fun bundlesUiState(state: AppState): BundlesUiState {
    val home = state.home ?: return BundlesUiState()
    val summary = { bundle: PlayerBundle ->
        val members = bundle.members.mapNotNull { player(state, it) }
        BundleSummary(
            bundle = bundle,
            name = members.firstOrNull()?.name ?: bundle.main.value,
            providers = members.mapNotNull(::provider).distinct(),
        )
    }
    val held = state.changes.changes.bundles().mapNotNull { home.bundleOf(it.main) }
    return BundlesUiState(
        suggested = home.suggestedBundles().map(summary),
        bundles = held.map(summary).sortedBy { it.name.lowercase() },
        single =
        players(state)
            .filter { !it.capabilities.isGroup && home.bundleOf(it.id) == null }
            .sortedBy { it.name.lowercase() },
    )
}

/** Each of [bundles] made at once, as the bundles page's Bundle all does: one step for Undo. */
internal fun App.bundleAll(bundles: List<PlayerBundle>) {
    reduce { state ->
        val generated = state.generated ?: return@reduce state
        state.copy(changes = state.changes.with(bundles.map { LayoutChange.Bundle(it) }, generated))
    }
}

/** Takes [member] into [shown]'s bundle or out of it; a bundle of fewer than two is none. */
internal fun App.toggleBundled(shown: BundleEditUiState, member: ControlId) {
    val stored = shown.stored?.members ?: listOf(shown.main)
    val next = if (member in shown.members) stored - member else stored + member
    val roles = shown.stored?.roles.orEmpty().filterValues { it in next }
    change(
        if (next.size < 2) {
            LayoutChange.Unbundle(shown.main)
        } else {
            LayoutChange.Bundle(PlayerBundle(main = shown.main, members = next, roles = roles))
        },
    )
}

/** [member] takes [role] for all of [shown]'s bundle. */
internal fun App.setRole(shown: BundleEditUiState, role: BundleRole, member: ControlId) {
    val stored = shown.stored ?: return
    change(LayoutChange.Bundle(stored.copy(roles = stored.roles + (role to member))))
}

/** The players of [main]'s bundle each on its own again. */
internal fun App.dissolve(main: ControlId) {
    change(LayoutChange.Unbundle(main))
}

/** Where a player is and what provides it ("Living Room · Google Cast"). */
internal fun detail(player: PlayerUiState): String? =
    listOfNotNull(player.room, provider(player)).joinToString(Formats.SEPARATOR).ifEmpty { null }

/** The members by name; two of one name, as one speaker in two integrations, each with what provides it. */
internal fun labels(players: List<PlayerUiState>): List<String> {
    val repeated = players.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
    return players.map { player ->
        val provider = provider(player)?.takeIf { player.name in repeated }
        if (provider == null) player.name else "${player.name} ($provider)"
    }
}

/** What provides a player, by the name it goes by, so that the same speaker in two integrations can be told apart. */
internal fun provider(player: PlayerUiState): String? {
    val integration = player.integration.ifEmpty { return null }
    return providers[integration] ?: integration.split('_').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
}

private val providers =
    mapOf(
        "androidtv" to "Android TV",
        "androidtv_remote" to "Android TV",
        "apple_tv" to "Apple TV",
        "bang_olufsen" to "Bang & Olufsen",
        "bluesound" to "Bluesound",
        "braviatv" to "Sony Bravia",
        "cast" to "Google Cast",
        "denonavr" to "Denon AVR",
        "dlna_dmr" to "DLNA",
        "heos" to "HEOS",
        "linkplay" to "LinkPlay",
        "music_assistant" to "Music Assistant",
        "philips_js" to "Philips TV",
        "samsungtv" to "Samsung TV",
        "sonos" to "Sonos",
        "spotify" to "Spotify",
        "squeezebox" to "Squeezebox",
        "webostv" to "LG webOS",
        "yamaha_musiccast" to "MusicCast",
    )
