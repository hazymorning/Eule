package io.github.hazymorning.zuhause.feature.now

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState

/**
 * What Home's head tells, in the rows of Settings that set the app up, with how many of its topics the user sees once
 * that is known. It opens the page of it.
 */
@Composable
internal fun NowSetUpRow(host: Host, pages: Pages) {
    val model = remember(host) { NowModel.of(host) }
    val seen by model.state.collectUiState { state -> state.choices?.let { shownTopics(it).size } }
    NowSetUpRow(seen = seen, onOpen = { pages.open(NowSettingsKey) })
}

/** That row, with how many of the topics the user sees ([seen]), none while that is not known. */
@Composable
internal fun NowSetUpRow(seen: Int?, onOpen: () -> Unit) {
    val total = NowTopic.entries.size
    ListRow(
        title = stringResource(R.string.now_name),
        detail = seen?.let { pluralStringResource(R.plurals.now_topics_on, total, it, total) },
        mark = RowMark.Next,
        onTap = onOpen,
    )
}

/** The page of what Home's head tells, on its key, which a pull down closes ([onClose]). */
@Composable
internal fun NowSettingsEntry(host: Host, onClose: () -> Unit) {
    val model = remember(host) { NowModel.of(host) }
    val state by model.state.collectUiState { it }
    NowSettingsScreen(
        state = state,
        onChoice = { topic, isOn -> state.choices?.let { model.change(it.with(topic, isOn)) } },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        onClose = onClose,
    )
}

/**
 * What Home's head tells: each topic as a switch, which the user turns on or off for themselves on every device they
 * sign in on ([onChoice]). Nothing changes until the home has told the user's choices. A pull down closes the page
 * ([onClose]).
 */
@Composable
internal fun NowSettingsScreen(
    state: NowState,
    onChoice: (NowTopic, Boolean) -> Unit,
    contentPadding: PaddingValues,
    onClose: (() -> Unit)? = null,
) {
    val choices = state.choices
    TitledList(
        title = stringResource(R.string.now_name),
        subtitle = stringResource(R.string.now_settings_subtitle),
        contentPadding = contentPadding,
        onClose = onClose,
    ) {
        item(key = TOPICS) {
            SettingsSection(title = null) {
                SettingsGroup(
                    rows =
                    NowTopic.entries.map { topic ->
                        {
                            SwitchBar(
                                label = stringResource(topicName(topic)),
                                isOn = choices?.isOn(topic) == true,
                                onToggle = { onChoice(topic, it) },
                                detail = topicDetail(topic),
                                isEnabled = choices != null,
                            )
                        }
                    },
                )
            }
        }
    }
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

private const val TOPICS = "topics"
