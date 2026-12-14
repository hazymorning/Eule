package io.github.hazymorning.malu.ui.onboarding

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.Setup
import io.github.hazymorning.malu.content.Imported
import io.github.hazymorning.malu.content.Transfer
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.settings.installFonts
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import kotlinx.coroutines.launch

/**
 * Asked once, after the first login: start with the ready Malu dashboard, with an empty one, or with a backup.
 * Everything can be made by hand, but nothing has to be. Once [interactive] is false, as while the screen fades out
 * after the start, it only shows what it showed last.
 */
@Composable
fun SetupScreen(graph: AppGraph, setup: Setup, interactive: Boolean = true) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val toasts = remember { SnackbarHostState() }
    var importing by remember { mutableStateOf(false) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null || importing) return@rememberLauncherForActivityResult
        importing = true
        scope.launch {
            fun say(message: Int) {
                scope.launch { toasts.showSnackbar(resources.getString(message)) }
            }
            try {
                when (val imported = runCatching { Transfer.read(context, uri) }.getOrNull()) {
                    null -> say(R.string.import_unknown)
                    Imported.TooLarge -> say(R.string.import_too_large)
                    is Imported.Everything -> when {
                        imported.blocks.isEmpty() -> say(R.string.import_unknown)
                        // The fonts come only with the blocks they belong to.
                        graph.startWith(imported.blocks) -> installFonts(graph, imported)
                    }
                    is Imported.Single -> graph.startWith(listOf(imported.block))
                }
            } finally {
                importing = false
            }
        }
    }
    StartChoice(
        setup = setup,
        onMalu = { if (interactive) graph.buildMaluDashboard() },
        onEmpty = { if (interactive) graph.startEmpty() },
        onImport = { if (interactive && !importing) pick.launch(arrayOf("*/*")) },
        importing = importing,
        toasts = toasts,
    )
}

/**
 * The choice itself, apart from what it does, so that each of its states can be looked at. While a file is [importing],
 * nothing else can be chosen.
 */
@Composable
fun StartChoice(
    setup: Setup,
    onMalu: () -> Unit,
    onEmpty: () -> Unit,
    onImport: () -> Unit,
    importing: Boolean = false,
    toasts: SnackbarHostState? = null,
) {
    val building = setup is Setup.Building
    Box(Modifier.fillMaxSize().testTag("setup")) {
        BoxWithConstraints(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .heightIn(min = maxHeight)
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = Spacing.screen)
                    .padding(top = Spacing.top, bottom = Spacing.section),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.section)) { Question(setup, importing, onMalu, onEmpty) }
                // The import waits at the bottom where there is room, and follows the choice where there is not.
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.size(Spacing.section))
                QuietButton(
                    stringResource(R.string.import_backup_title),
                    onClick = onImport,
                    enabled = !building,
                    busy = importing,
                    modifier = Modifier.align(Alignment.CenterHorizontally).testTag("start-import"),
                )
            }
        }
        if (toasts != null) Toasts(toasts, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
    }
}

@Composable
private fun Question(setup: Setup, importing: Boolean, onMalu: () -> Unit, onEmpty: () -> Unit) {
    val palette = MaluTheme.palette
    val building = setup is Setup.Building
    Image(
        painterResource(R.drawable.brand_mark),
        contentDescription = null,
        colorFilter = ColorFilter.tint(palette.ink),
        modifier = Modifier.size(Sizes.mark),
    )
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
        Text(
            stringResource(R.string.setup_title),
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.semantics { heading() },
        )
        Text(stringResource(R.string.setup_concept), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sibling)) {
        BandRow(
            title = stringResource(R.string.setup_malu),
            state = stringResource(
                when (setup) {
                    is Setup.Building -> if (setup.connecting) R.string.setup_connecting else R.string.setup_building
                    Setup.Failed -> R.string.setup_failed
                    else -> R.string.examples_use_line
                },
            ),
            stateColor = if (setup == Setup.Failed) palette.danger else palette.inkMuted,
            glyph = Icons.Modules,
            busy = building,
            enabled = !importing,
            onClick = onMalu,
            onClickLabel = if (setup == Setup.Failed) stringResource(R.string.action_try_again) else null,
            tag = if (setup == Setup.Choose) stringResource(R.string.setup_recommended) else null,
            trailing = if (setup == Setup.Failed) {
                { Icon(Icons.Refresh, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(Sizes.glyph)) }
            } else {
                null
            },
            modifier = Modifier.testTag("start-malu").semantics { liveRegion = LiveRegionMode.Polite },
        )
        BandRow(
            title = stringResource(R.string.setup_skip),
            state = stringResource(R.string.setup_skip_line),
            glyph = Icons.Add,
            enabled = !building && !importing,
            onClick = onEmpty,
            modifier = Modifier.testTag("start-empty"),
        )
        Text(
            stringResource(R.string.setup_later),
            style = MaterialTheme.typography.bodyMedium,
            color = palette.inkMuted,
            modifier = Modifier.padding(horizontal = Spacing.inset),
        )
    }
}
