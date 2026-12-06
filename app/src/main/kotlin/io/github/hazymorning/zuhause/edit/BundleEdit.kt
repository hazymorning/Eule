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
import io.github.hazymorning.zuhause.haclient.playbackMembers
import io.github.hazymorning.zuhause.haclient.powerMembers
import io.github.hazymorning.zuhause.haclient.suggestedBundles
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.bundles
import io.github.hazymorning.zuhause.layout.with
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.media.player
import io.github.hazymorning.zuhause.media.players

/**
 * A player's bundle on its page: [player] itself; the other players it can show as one with, the main players of other
 * bundles too, those that look like the same speaker first, then those in its room, its [members] among them; and each
 * part that more than one member could take ([parts]). [stored] is the bundle as the user made it, with members the
 * home lacks now.
 */
internal data class BundleEditUiState(
    val player: PlayerUiState,
    val candidates: List<PlayerUiState>,
    val members: List<ControlId>,
    val parts: List<PartChoice>,
    val stored: PlayerBundle?,
) {
    val main: ControlId get() = player.id
}

/**
 * A part members of a bundle take for all of them, in the order its page lists them: the members that can take [role]
 * could, all of them for playback; one member takes it, or one or more where [isMany].
 */
internal enum class BundlePart(val role: BundleRole?, val isMany: Boolean = false) {
    Playback(role = null, isMany = true),
    Cover(BundleRole.Cover),
    Volume(BundleRole.Volume),
    Sources(BundleRole.Sources),
    Power(BundleRole.Power, isMany = true),
    Remote(BundleRole.Remote),
}

/**
 * A [part] of a bundle that more than one of its [members] could take, and those that take it ([chosen]); for the
 * cover, none while it comes from the member that leads.
 */
internal data class PartChoice(val part: BundlePart, val members: List<PlayerUiState>, val chosen: List<ControlId>)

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
            .filter { it.id in members || !it.isAuxiliary }
            .mapNotNull { player(state, it.id) }
            .sortedWith(
                compareBy(
                    { twin.isEmpty() || bundleName(it.name) != twin },
                    { it.room != player.room },
                    { it.name.lowercase() },
                ),
            )
    val parts =
        bundle?.let { held ->
            BundlePart.entries.mapNotNull { part ->
                val able = part.role?.let { home.membersFor(held, it) } ?: held.members
                val chosen =
                    when (part) {
                        BundlePart.Playback -> held.playbackMembers()
                        BundlePart.Power -> home.powerMembers(held)
                        else -> listOfNotNull(part.role?.let { home.memberFor(held, it) })
                    }
                val shown = able.mapNotNull { id -> (candidates + player).find { it.id == id } }
                PartChoice(part, shown, chosen).takeIf { shown.size > 1 }
            }
        }
    return BundleEditUiState(
        player = player,
        candidates = candidates,
        members = members,
        parts = parts.orEmpty(),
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
    val stored = shown.stored ?: PlayerBundle(main = shown.main, members = listOf(shown.main))
    val next = if (member in shown.members) stored.members - member else stored.members + member
    change(if (next.size < 2) LayoutChange.Unbundle(shown.main) else LayoutChange.Bundle(stored.of(next)))
}

/**
 * [member] takes [role] for all of [shown]'s bundle, in place of the one that took it; none leaves it to the one the
 * bundle picks, and the cover to the member that leads.
 */
internal fun App.setRole(shown: BundleEditUiState, role: BundleRole, member: ControlId?) {
    val stored = shown.stored ?: return
    val roles = if (member == null) stored.roles - role else stored.roles + (role to member)
    change(LayoutChange.Bundle(stored.copy(roles = roles)))
}

/**
 * Takes [member] in or out of those that take [part] for all of [shown]'s bundle, its playback or its power; the last
 * one stays in.
 */
internal fun App.toggleTaking(shown: BundleEditUiState, part: BundlePart, member: ControlId) {
    val stored = shown.stored ?: return
    val chosen = shown.parts.find { it.part == part }?.chosen.orEmpty().toSet()
    val next = if (member in chosen) chosen - member else chosen + member
    if (next.isEmpty()) return
    val bundle =
        if (part == BundlePart.Power) {
            stored.copy(power = next, roles = stored.roles - BundleRole.Power)
        } else {
            stored.withPlayback(next)
        }
    change(LayoutChange.Bundle(bundle))
}

// This bundle of [members], with its parts named only as far as they name those.
private fun PlayerBundle.of(members: List<ControlId>): PlayerBundle {
    val kept = { named: Set<ControlId>? -> named?.filterTo(mutableSetOf()) { it in members }?.ifEmpty { null } }
    return copy(members = members, roles = roles.filterValues { it in members }, power = kept(power))
        .withPlayback(kept(playback))
}

// This bundle with [chosen] for its playback, which names none while they are all of its members, so that those it
// takes in later count too.
private fun PlayerBundle.withPlayback(chosen: Set<ControlId>?): PlayerBundle =
    copy(playback = chosen?.takeIf { it != members.toSet() })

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
