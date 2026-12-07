package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.HomeAssistantClient
import io.github.hazymorning.zuhause.haclient.Notification
import io.github.hazymorning.zuhause.haclient.PendingUpdate
import io.github.hazymorning.zuhause.haclient.Person
import io.github.hazymorning.zuhause.haclient.Repair
import io.github.hazymorning.zuhause.haclient.User
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.dismiss
import io.github.hazymorning.zuhause.haclient.ignore
import io.github.hazymorning.zuhause.haclient.install
import io.github.hazymorning.zuhause.haclient.notifications
import io.github.hazymorning.zuhause.haclient.repairs
import io.github.hazymorning.zuhause.haclient.setSystemData
import io.github.hazymorning.zuhause.haclient.setUserData
import io.github.hazymorning.zuhause.haclient.signedIn
import io.github.hazymorning.zuhause.haclient.skip
import io.github.hazymorning.zuhause.haclient.systemData
import io.github.hazymorning.zuhause.haclient.userData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.emptyFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * What is going on now, as the card at the end of Home's head, its list and its page in Settings show it: one for the
 * app for as long as it runs ([of]). While one of them shows, it follows the home, what Home Assistant says beyond it,
 * who is signed in, the rules of who sees what, the user's own choices, and the time by the minute.
 */
internal class NowModel private constructor(private val host: Host) {
    private val stored = host.stored(DISMISSED, Dismissed.serializer())

    // What the user dismissed on this phone; null until it is read.
    private val dismissed = MutableStateFlow<Map<String, String>?>(null)

    // What goes away on Home Assistant, for everyone.
    private val pending = MutableStateFlow(Pending())

    init {
        host.scope.launch {
            dismissed.value = stored.read()?.signatures.orEmpty()
            // Each change is kept in turn, so that the last is the one kept.
            dismissed.drop(1).filterNotNull().collect { stored.write(Dismissed(it)) }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val said: Flow<Said> =
        host.state
            .map { it.home != null }
            .distinctUntilChanged()
            .flatMapLatest { isSignedIn -> if (isSignedIn) said(host.client) else flowOf(Said()) }

    /** What is going on now, for the minute it is. */
    val state: StateFlow<NowState> =
        combine(said, host.state, dismissed, clock()) { said, shown, dismissed, (pending, now) ->
            val home = shown.home ?: return@combine NowState(now = now)
            val input = NowInput(home, shown.layout, said.notes, said.repairs, said.isAdmin, now)
            nowState(said, input, dismissed, pending)
        }.flowOn(Dispatchers.Default)
            .stateIn(host.scope, SharingStarted.WhileSubscribed(KEEP_FOLLOWING), NowState(now = Instant.now()))

    /** Dismisses [entries]: on Home Assistant, for everyone, where they go away there; else on this phone. */
    fun dismiss(entries: List<NowEntry>) {
        dismissed.update { kept -> kept?.let { dismissing(entries, it) } }
        for (entry in entries.flatMap { it.standsFor }) {
            val server = entry.server ?: continue
            pending.update { it.started(entry.key) }
            host.scope.launch {
                val isDone =
                    when (server) {
                        is ServerDismissal.Note -> host.client.dismiss(server.notification)
                        is ServerDismissal.Issue -> host.client.ignore(server.repair)
                        is ServerDismissal.Skip -> host.client.skip(server.update)
                    }
                pending.update { if (isDone) it.done(entry.key, Instant.now()) else it.failed(entry.key) }
            }
        }
    }

    /** Installs [update]; its progress shows as the home tells it. */
    fun install(update: PendingUpdate) {
        host.scope.launch { host.client.install(update) }
    }

    /** Keeps [rules] for everyone in the home, which only an administrator may; says whether the home took them. */
    suspend fun keep(rules: NowRules): Boolean = host.client.setSystemData(NOW_KEY, rules.toJson())

    /** Keeps [choices] for the user signed in, on each device they sign in on; says whether the home took them. */
    suspend fun keep(choices: NowChoices): Boolean = host.client.setUserData(NOW_KEY, choices.toJson())

    // The time now, with what goes away on Home Assistant then: anew at the start of each minute, as that changes, and
    // as an entry dismissed there is due back.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun clock(): Flow<Pair<Pending, Instant>> =
        pending.transformLatest { pending ->
            while (true) {
                val now = Instant.now()
                emit(pending to now)
                val minute = now.truncatedTo(ChronoUnit.MINUTES).plus(1, ChronoUnit.MINUTES)
                val next = pending.until(now)?.takeIf { it < minute } ?: minute
                delay(Duration.between(now, next).toMillis())
            }
        }

    // What is going on now for the user, out of [said] and [input]. No entry shows until it is known who the user is,
    // what the rules and their own choices are and what they dismissed, so that none shows to someone it is not for.
    // A dismissal that has gone is no longer kept.
    private fun nowState(said: Said, input: NowInput, dismissed: Map<String, String>?, pending: Pending): NowState {
        val home = input.home
        val viewer = home.people.viewer(said.user?.id)
        val topics = said.topicsOf(viewer)
        val shown =
            if (topics == null || dismissed == null) {
                null
            } else {
                val found = nowEntries(input, topics)
                shownEntries(found.entries, found.known, dismissed, pending.keys(input.now))
            }
        if (shown != null && shown.dismissed != dismissed) this.dismissed.compareAndSet(dismissed, shown.dismissed)
        val weather = home.weather
        return NowState(
            entries = shown?.let { sortEntries(groupAlike(it.entries), input.now) }.orEmpty(),
            weather = weather,
            isWeatherUnavailable = weather != null && home.states[weather.control] == ControlState.Unavailable,
            outlook = weather?.let { outlook(it, input.now, ZoneId.systemDefault()) }.orEmpty(),
            people = home.people,
            viewer = viewer,
            rules = said.rules,
            choices = said.choices,
            isAdmin = said.isAdmin,
            now = input.now,
        )
    }

    companion object {
        /** The app's one model, which [host] keeps. */
        fun of(host: Host): NowModel = host.kept(NowModel::class) { NowModel(host) }
    }
}

/**
 * What is going on now: the [entries] that show, in their order; the [weather] now, out of reach or not
 * ([isWeatherUnavailable]), and its [outlook]. The [people] of the home, the person the user is ([viewer]), the [rules]
 * of who sees what and the user's own [choices], each null until the home has told it, and whether the user is an
 * administrator ([isAdmin]), who changes the rules and skips updates for everyone. [now] is the time it holds for.
 */
internal data class NowState(
    val entries: List<NowEntry> = emptyList(),
    val weather: Weather? = null,
    val isWeatherUnavailable: Boolean = false,
    val outlook: List<Outlook> = emptyList(),
    val people: List<Person> = emptyList(),
    val viewer: ControlId? = null,
    val rules: NowRules? = null,
    val choices: NowChoices? = null,
    val isAdmin: Boolean = false,
    val now: Instant,
)

// What Home Assistant says beyond the home: who is signed in, the rules and the user's own choices, each null until it
// is told, the notifications, and the issues to repair, which only an administrator is shown.
private data class Said(
    val user: User? = null,
    val rules: NowRules? = null,
    val choices: NowChoices? = null,
    val notes: List<Notification> = emptyList(),
    val repairs: List<Repair> = emptyList(),
) {
    val isAdmin: Boolean get() = user?.isAdmin == true

    // The topics the person [viewer] sees ([shownTopics]); null until all that decides it is told.
    fun topicsOf(viewer: ControlId?): Set<NowTopic>? {
        val rules = rules ?: return null
        val choices = choices ?: return null
        return if (user == null) null else shownTopics(rules, choices, viewer)
    }
}

// What [client]'s Home Assistant says beyond the home while collected. The issues to repair are asked for only while
// the user is an administrator.
@OptIn(ExperimentalCoroutinesApi::class)
private fun said(client: HomeAssistantClient): Flow<Said> {
    val users =
        client.signedIn.distinctUntilChanged().flatMapLatest { user ->
            val repairs = if (user.isAdmin) client.repairs(Locale.getDefault().language) else emptyFlow()
            repairs.onStart { emit(emptyList()) }.map { Said(user = user, repairs = it) }
        }
    return combine(
        users.onStart { emit(Said()) },
        client.systemData(NOW_KEY).map<JsonElement?, NowRules?> { NowRules.of(it) }.onStart { emit(null) },
        client.userData(NOW_KEY).map<JsonElement?, NowChoices?> { NowChoices.of(it) }.onStart { emit(null) },
        client.notifications,
    ) { user, rules, choices, notes -> user.copy(rules = rules, choices = choices, notes = notes) }
}

// The file the dismissals on this phone are kept in.
private const val DISMISSED = "now_dismissed"

// How long the model goes on following the home after the last part that shows it is gone, such as across a rotation.
private const val KEEP_FOLLOWING = 5_000L
