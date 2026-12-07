package io.github.hazymorning.zuhause.feature.now

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.navigation.StepList
import io.github.hazymorning.zuhause.design.settings.Hint
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.Person

/**
 * What Home's head tells, in the rows of Settings that set the app up, with how many of its topics the user sees once
 * that is known. It opens the page of it.
 */
@Composable
internal fun NowSetUpRow(host: Host, pages: Pages) {
    val model = remember(host) { NowModel.of(host) }
    val seen by model.state.collectUiState { it.seenTopics()?.size }
    val total = NowTopic.entries.size
    ListRow(
        title = Formats.now(LocalConfiguration.current.locales[0]),
        detail = seen?.let { pluralStringResource(R.plurals.now_topics_on, total, it, total) },
        mark = RowMark.Next,
        onTap = { pages.open(NowSettingsKey) },
    )
}

/** The page of what Home's head tells, on its key; a topic's row under who sees what opens that topic's page. */
@Composable
internal fun NowSettingsEntry(host: Host, pages: Pages) {
    val model = remember(host) { NowModel.of(host) }
    val state by model.state.collectUiState { it }
    NowSettingsScreen(
        state = state,
        onChoice = { topic, isOn -> state.choices?.let { model.change(it.with(topic, isOn)) } },
        onAudience = { pages.open(NowAudienceKey(it.key)) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    )
}

/** The page of who sees a topic, on its key; it closes for anyone but an administrator, and for a topic not known. */
@Composable
internal fun NowAudienceEntry(host: Host, pages: Pages, key: NowAudienceKey) {
    val model = remember(host) { NowModel.of(host) }
    val state by model.state.collectUiState { it }
    val topic = NowTopic.entries.find { it.key == key.topic }
    val rules = state.rules
    if (topic == null || !state.isAdmin || rules == null) {
        // Until the home has told who the user is and its rules, nothing shows; then the page closes where it is not
        // theirs to change.
        if (topic == null || state.isKnown) LaunchedEffect(key) { pages.close(key) }
        return
    }
    AudienceScreen(
        topic = topic,
        audience = rules.audienceOf(topic),
        people = state.people.filter { it.userId != null },
        onAudience = { model.change(rules.with(topic, it)) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    )
}

/**
 * What Home's head tells. For me: each topic as a switch, which the user turns off for themselves on every device they
 * sign in on ([onChoice]); a topic the home does not show them lies off and receded. Who sees what: each topic with
 * whom the home shows it to, which an administrator opens to change ([onAudience]) and anyone else only reads.
 * Nothing changes until the home has told the user's choices and its rules.
 */
@Composable
internal fun NowSettingsScreen(
    state: NowState,
    onChoice: (NowTopic, Boolean) -> Unit,
    onAudience: (NowTopic) -> Unit,
    contentPadding: PaddingValues,
) {
    val rules = state.rules
    val choices = state.choices
    StepList(
        title = Formats.now(LocalConfiguration.current.locales[0]),
        subtitle = stringResource(R.string.now_settings_subtitle),
        contentPadding = contentPadding,
    ) {
        item(key = FOR_ME) {
            SettingsSection(title = stringResource(R.string.now_for_me)) {
                SettingsGroup(
                    rows =
                    NowTopic.entries.map { topic ->
                        {
                            val isForThem = rules?.audienceOf(topic)?.includes(state.viewer) != false
                            val notForThem = stringResource(R.string.now_not_for_you)
                            SwitchBar(
                                label = stringResource(topicName(topic)),
                                isOn = isForThem && choices?.isOn(topic) == true,
                                onToggle = { onChoice(topic, it) },
                                detail = if (isForThem) topicDetail(topic) else notForThem,
                                isEnabled = rules != null && choices != null && isForThem,
                            )
                        }
                    },
                )
            }
        }
        item(key = WHO_SEES) {
            SettingsSection(title = stringResource(R.string.now_who_sees)) {
                val canChange = state.isAdmin && rules != null
                SettingsGroup(
                    rows =
                    NowTopic.entries.map { topic ->
                        {
                            ListRow(
                                title = stringResource(topicName(topic)),
                                detail = rules?.let { audienceSummary(it.audienceOf(topic), state.people) },
                                mark = if (canChange) RowMark.Next else RowMark.None,
                                onTap = { onAudience(topic) }.takeIf { canChange },
                                isPlain = true,
                            )
                        }
                    },
                )
                if (!state.isAdmin) Hint(stringResource(R.string.now_admin_only))
            }
        }
    }
}

/**
 * Who sees a topic: everyone, only the people chosen, everyone but them, or nobody, one of which the [audience] is;
 * then, for the two that name people, the people of the home who sign in, each taken in or out with a switch. Each
 * change holds at once for everyone in the home ([onAudience]).
 */
@Composable
internal fun AudienceScreen(
    topic: NowTopic,
    audience: Audience,
    people: List<Person>,
    onAudience: (Audience) -> Unit,
    contentPadding: PaddingValues,
) {
    val named = audience.named()
    StepList(
        title = stringResource(topicName(topic)),
        subtitle = stringResource(R.string.now_audience_subtitle),
        contentPadding = contentPadding,
    ) {
        item(key = CHOICE) {
            SettingsSection(title = null) {
                SettingsGroup(
                    rows =
                    AudienceKind.entries.map { kind ->
                        {
                            ListRow(
                                title = stringResource(kind.words),
                                mark = if (kind == audience.kind) RowMark.Selected else RowMark.Unselected,
                                onTap = { if (kind != audience.kind) onAudience(kind.of(named)) },
                            )
                        }
                    },
                )
            }
        }
        if (audience is Audience.Only || audience is Audience.Except) {
            item(key = PEOPLE) {
                SettingsSection(title = stringResource(R.string.now_people)) {
                    if (people.isEmpty()) {
                        Hint(stringResource(R.string.now_no_people))
                    } else {
                        SettingsGroup(
                            rows =
                            people.map { person ->
                                {
                                    SwitchBar(
                                        label = person.name,
                                        isOn = person.id.value in named,
                                        onToggle = { isIn ->
                                            val chosen = if (isIn) named + person.id.value else named - person.id.value
                                            onAudience(audience.kind.of(chosen))
                                        },
                                    )
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

/** Whom a topic shows to, in short: "Everyone", "Only Anna, Ben", "Everyone but Mia", "Nobody". */
@Composable
internal fun audienceSummary(audience: Audience, people: List<Person>): String {
    val names = audience.named().map { id -> people.find { it.id.value == id }?.name ?: id }.joinToString(NAMES)
    return when {
        audience is Audience.Only && names.isNotEmpty() -> stringResource(R.string.now_only_named, names)
        audience is Audience.Except && names.isNotEmpty() -> stringResource(R.string.now_except_named, names)
        audience is Audience.Only || audience == Audience.Nobody -> stringResource(R.string.now_nobody)
        else -> stringResource(R.string.now_everyone)
    }
}

// The four ways a topic shows, in the order the page offers them, each with its words and how it holds [named]
// people, where it names any.
private enum class AudienceKind(@StringRes val words: Int) {
    Everyone(R.string.now_everyone),
    Only(R.string.now_only),
    Except(R.string.now_except),
    Nobody(R.string.now_nobody);

    fun of(named: List<String>): Audience =
        when (this) {
            Everyone -> Audience.Everyone
            Only -> Audience.Only(named)
            Except -> Audience.Except(named)
            Nobody -> Audience.Nobody
        }
}

private val Audience.kind: AudienceKind
    get() =
        when (this) {
            Audience.Everyone -> AudienceKind.Everyone
            is Audience.Only -> AudienceKind.Only
            is Audience.Except -> AudienceKind.Except
            Audience.Nobody -> AudienceKind.Nobody
        }

// The people an audience names, by their person entity; none for everyone and nobody.
private fun Audience.named(): List<String> =
    when (this) {
        is Audience.Only -> people
        is Audience.Except -> people
        Audience.Everyone, Audience.Nobody -> emptyList()
    }

// The topics the user sees once the home has told its rules and their choices.
private fun NowState.seenTopics(): Set<NowTopic>? {
    val rules = rules ?: return null
    val choices = choices ?: return null
    return shownTopics(rules, choices, viewer)
}

@StringRes
private fun topicName(topic: NowTopic): Int =
    when (topic) {
        NowTopic.Weather -> R.string.now_topic_weather
        NowTopic.Alarms -> R.string.now_topic_alarms
        NowTopic.Openings -> R.string.now_topic_openings
        NowTopic.Updates -> R.string.now_topic_updates
        NowTopic.System -> R.string.now_topic_system
        NowTopic.Batteries -> R.string.now_topic_batteries
    }

// What a topic tells of, under its switch.
@Composable
private fun topicDetail(topic: NowTopic): String =
    when (topic) {
        NowTopic.Weather -> stringResource(R.string.now_topic_weather_detail)
        NowTopic.Alarms -> stringResource(R.string.now_topic_alarms_detail)
        NowTopic.Openings -> stringResource(R.string.now_topic_openings_detail)
        NowTopic.Updates -> stringResource(R.string.now_topic_updates_detail)
        NowTopic.System -> stringResource(R.string.now_topic_system_detail)
        NowTopic.Batteries ->
            stringResource(
                R.string.now_topic_batteries_detail,
                Formats.percentage(LOW_BATTERY, LocalConfiguration.current.locales[0]),
            )
    }

private const val FOR_ME = "for_me"
private const val WHO_SEES = "who_sees"
private const val CHOICE = "choice"
private const val PEOPLE = "people"

// Between the names of the people an audience names.
private const val NAMES = ", "
