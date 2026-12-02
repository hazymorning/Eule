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
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.licenceParagraphs
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The open-source works the app ships with, each under its licence; a tap shows the licence's text ([onOpen]). */
@Composable
fun LicencesScreen(
    onBack: () -> Unit,
    onOpen: (Notice) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    HeaderList(
        header = { ScreenHeader(title = stringResource(R.string.settings_licences), onBack = onBack) },
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        item {
            SettingsGroup(
                rows =
                Notice.entries.map { notice ->
                    {
                        ListRow(
                            title = notice.title,
                            detail = notice.licence,
                            mark = RowMark.Opens,
                            onTap = { onOpen(notice) },
                        )
                    }
                },
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
}

/** The text of [notice]'s licence under the work's name, read from the app's assets. */
@Composable
@Suppress("InjectDispatcher") // The assets are files, read where files are read.
fun LicenceScreen(notice: Notice, onBack: () -> Unit, contentPadding: PaddingValues, modifier: Modifier = Modifier) {
    val assets = LocalContext.current.assets
    val paragraphs by produceState(initialValue = emptyList<String>(), notice) {
        value =
            withContext(Dispatchers.IO) {
                listOfNotNull(notice.holder) +
                    licenceParagraphs(assets.open(notice.file).use { it.readBytes().decodeToString() })
            }
    }
    HeaderList(
        header = { ScreenHeader(title = notice.title, subtitle = notice.licence, onBack = onBack) },
        contentPadding = contentPadding,
        modifier = modifier,
    ) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.sectionHeader),
            ) {
                paragraphs.forEach { Text(text = it, style = Zuhause.type.body, colour = Zuhause.colours.ink) }
            }
        }
    }
}
