package io.github.hazymorning.zuhause.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.licenceParagraphs
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The open-source works the app ships with, each under its licence; a tap shows the licence's text ([onOpen]). Where
 * it [closes], a pull down goes back from the page.
 */
@Composable
fun LicencesScreen(
    onOpen: (Notice) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    closes: Boolean = false,
) {
    TitledList(
        title = stringResource(R.string.settings_licences),
        contentPadding = contentPadding,
        modifier = modifier,
        closes = closes,
    ) {
        item {
            SettingsGroup(
                rows =
                Notice.entries.map { notice ->
                    {
                        ListRow(title = notice.title, detail = notice.licence, onTap = { onOpen(notice) })
                    }
                },
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
}

/**
 * The text of [notice]'s licence under the work's name, read from the app's assets. Where it [closes], a pull down
 * goes back from the page.
 */
@Composable
@Suppress("InjectDispatcher") // The assets are files, read where files are read.
fun LicenceScreen(
    notice: Notice,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    closes: Boolean = false,
) {
    val assets = LocalContext.current.assets
    val paragraphs by produceState(initialValue = emptyList<String>(), notice) {
        value =
            withContext(Dispatchers.IO) {
                listOfNotNull(notice.holder) +
                    licenceParagraphs(assets.open(notice.file).use { it.readBytes().decodeToString() })
            }
    }
    TitledList(
        title = notice.title,
        subtitle = notice.licence,
        contentPadding = contentPadding,
        modifier = modifier,
        closes = closes,
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.heading),
            ) {
                paragraphs.forEach { Text(text = it, style = Zuhause.type.body, colour = Zuhause.colours.textPrimary) }
            }
        }
    }
}
