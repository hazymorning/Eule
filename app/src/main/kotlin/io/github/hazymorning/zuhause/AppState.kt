package io.github.hazymorning.zuhause

import io.github.hazymorning.zuhause.card.sizeRules
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.feature.HomeState
import io.github.hazymorning.zuhause.haclient.ActiveAddress
import io.github.hazymorning.zuhause.haclient.Connection
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.SignIn
import io.github.hazymorning.zuhause.haclient.hasSameStructure
import io.github.hazymorning.zuhause.layout.GeneratedLayout
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.SelfSetup
import io.github.hazymorning.zuhause.layout.SetupInput
import io.github.hazymorning.zuhause.layout.UseRecord
import io.github.hazymorning.zuhause.layout.rerank
import java.time.Instant

/**
 * What more than one screen reads, the blocks among them ([HomeState]). Only [App] holds it, and only its reducers
 * below change it.
 */
data class AppState(
    /** The unencrypted files are read: the first frame may draw. */
    val isRestored: Boolean = false,
    /** `sign_in.json` exists, until it is decrypted; from then on the client has a sign-in. */
    val isSignedIn: Boolean = false,
    /** The signed-in server; kept when the server ended the sign-in, null after sign-out. */
    val server: Server? = null,
    /** The client's home while signed in, as the blocks show it. */
    override val home: Home? = null,
    val connection: Connection = Connection.Reconnecting,
    val activeAddress: ActiveAddress? = null,
    val homeOnlyAway: Boolean = false,
    /** Not connected for the notice delay. */
    val isNoticeShown: Boolean = false,
    /** Reconnecting for longer than the server counts as reachable. */
    val isUnreachable: Boolean = false,
    /** Wall time, in epoch milliseconds, the home was last live: the notice's "as of". */
    val lastKnownAt: Long? = null,
    override val changes: LayoutChangeRecord = LayoutChangeRecord(),
    /** Counted live and stored; self-setup reads it only as of the last re-rank, through [setupInput]. */
    val use: UseRecord = UseRecord(),
    val setupInput: SetupInput? = null,
    /** Self-setup's result for [home]'s structure and [setupInput], or the previous one while that runs. */
    val generated: GeneratedLayout? = null,
    override val layout: HomeLayout? = null,
    /** A re-rank's generation runs: no frame draws, so none shows the order it replaces. */
    val isReranking: Boolean = false,
) : HomeState

/** The state the stored files give at a cold start. */
fun AppState.restored(
    home: Home?,
    isSignedIn: Boolean,
    changes: LayoutChangeRecord?,
    use: UseRecord?,
    lastKnownAt: Long?,
): AppState {
    val record = changes ?: LayoutChangeRecord()
    return copy(
        isSignedIn = isSignedIn,
        home = home.takeIf { isSignedIn }?.let { features.shown(it, record.changes) },
        changes = record,
        use = use ?: UseRecord(),
        lastKnownAt = lastKnownAt,
    )
}

/** Signed out: no server, no changes, no use; what the client reports stays. */
fun AppState.signedOut(): AppState =
    AppState(
        isRestored = isRestored,
        connection = connection,
        activeAddress = activeAddress,
        homeOnlyAway = homeOnlyAway,
        isNoticeShown = isNoticeShown,
        isUnreachable = isUnreachable,
    )

/**
 * The client's home, shown only while signed in, and as the blocks show it, such as with the user's bundles of players
 * standing in for their members. Its prior is copied into use once per sign-in.
 */
fun AppState.withHome(home: Home?): AppState {
    val shown = home.takeIf { isSignedIn }?.let { features.shown(it, changes.changes) }
    val prior = shown?.prior.orEmpty()
    if (use.isPriorFetched || prior.isEmpty()) return copy(home = shown)
    val withPrior = { record: UseRecord -> record.copy(prior = prior, isPriorFetched = true) }
    return copy(home = shown, use = withPrior(use), setupInput = setupInput?.let { it.copy(use = withPrior(it.use)) })
}

fun AppState.withConnection(connection: Connection, now: Long): AppState {
    val isLeaving = this.connection == Connection.Connected && connection != Connection.Connected
    return copy(connection = connection, lastKnownAt = if (isLeaving) now else lastKnownAt)
}

/**
 * The client's sign-in. Without one the home goes; the server stays, so Connect can open on it. The changes and use
 * belong to one server: a server whose id differs from the stored one starts without them, and a stored record that
 * has no id yet adopts it.
 */
fun AppState.withSignIn(signIn: SignIn?): AppState {
    if (signIn == null) return copy(isSignedIn = false, home = null, generated = null)
    val id =
        signIn.server.id
            ?.value
            .orEmpty()
    val stored = changes.serverId
    val signedIn = copy(isSignedIn = true, server = signIn.server)
    return when {
        id.isEmpty() || id == stored -> signedIn
        stored.isEmpty() -> signedIn.copy(changes = changes.copy(serverId = id))
        else -> signedIn.copy(changes = LayoutChangeRecord(serverId = id), use = UseRecord(), setupInput = null)
    }
}

/**
 * The re-rank moment: use decays to [now], and the room order and favourites follow it in the next generation. The
 * controls unavailable now stay out of the favourites until the next one.
 */
fun AppState.reranked(now: Instant): AppState {
    val unavailable = home?.run { states.filterValues { it == ControlState.Unavailable }.keys }
    val ranked = generated?.let { use.rerank(generated = it, unavailable = unavailable.orEmpty(), now = now) }
    val rankedInput = setupInput?.copy(use = ranked ?: use)
    return if (unavailable == null || ranked == null) this else copy(use = ranked, setupInput = rankedInput)
}

/** Self-setup's [result] for [home] and [input], kept only if the state still has that structure and input. */
fun AppState.generated(result: GeneratedLayout, home: Home, input: SetupInput): AppState =
    if (setupInput == input && this.home?.hasSameStructure(home) == true) copy(generated = result) else this

/**
 * The setup input for the current home: built again when the created rooms, the proposal answer or the home's language
 * change, else the same instance. Its use is the one as of the last re-rank.
 */
fun AppState.withSetupInput(old: AppState, words: SetupWords): AppState {
    val language = home?.language
    val isSame = setupInput != null && changes === old.changes && language == old.home?.language
    return if (language == null || isSame) this else copy(setupInput = setupInputFor(language, words))
}

private fun AppState.setupInputFor(language: String, words: SetupWords): SetupInput {
    val input =
        SetupInput(
            createdRooms = changes.changes.filterIsInstance<LayoutChange.CreateRoom>(),
            proposal = changes.proposalAnswer,
            use = setupInput?.use ?: use,
            roomWords = words.roomWords(language),
            leftOutWords = words.leftOutWords,
            sizeRules = sizeRules,
            favouriteSlots = SectionForm.entries.associateWith(::favouriteSlotsOf),
        )
    return setupInput?.takeIf { it == input } ?: input
}

/** How many favourites Home shows in [form] before the page of all of them: two rows of them, or one that scrolls. */
internal fun favouriteSlotsOf(form: SectionForm): Int =
    when (form) {
        SectionForm.Grid -> Counts.favouriteSlots
        SectionForm.Row -> Counts.favouriteRowSlots
        SectionForm.Icons, SectionForm.Buttons -> Counts.favouriteIconSlots
    }

/**
 * The cold start's layout, before the first frame: self-setup on the last known home, the re-rank, and self-setup
 * again on the re-ranked use. Without a home there is nothing to generate yet.
 */
fun AppState.generatedAtStart(now: Instant): AppState {
    val home = home
    val input = setupInput
    if (home == null || input == null) return this
    val ranked = copy(generated = SelfSetup.generate(home, input)).reranked(now)
    return ranked.copy(generated = SelfSetup.generate(home, ranked.setupInput ?: input))
}
