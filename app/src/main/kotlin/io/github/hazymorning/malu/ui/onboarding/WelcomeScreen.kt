package io.github.hazymorning.malu.ui.onboarding

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.Field
import io.github.hazymorning.malu.ui.PrimaryButton
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The first screen: what Malu is, the Home Assistant found at home, and the address for any other. */
@Composable
fun WelcomeScreen(graph: AppGraph, onServer: (String) -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val discovery = remember { Discovery(context.applicationContext) }
    DisposableEffect(discovery) {
        discovery.start()
        onDispose { discovery.stop() }
    }
    val found by discovery.found.collectAsStateWithLifecycle()
    val failed by discovery.failed.collectAsStateWithLifecycle()
    var searchedLong by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SEARCH_TIME)
        searchedLong = true
    }
    val address = rememberTextFieldState()
    var checking by remember { mutableStateOf<String?>(null) }
    var rowError by remember { mutableStateOf<Pair<String, String>?>(null) }
    var fieldError by remember { mutableStateOf<String?>(null) }
    // A changed address is a new question: the old answer goes.
    LaunchedEffect(address) { snapshotFlow { address.text.toString() }.collect { fieldError = null } }

    // The answer shows where the question was asked: in the row that was tapped, or under the field. A new question
    // clears every old answer, so that none lingers, faded, while the screen waits.
    fun connect(input: String, fromRow: Boolean) {
        if (checking != null || input.isBlank()) return
        checking = if (fromRow) input else TYPED
        rowError = null
        fieldError = null
        scope.launch {
            try {
                when (val result = ServerCheck.check(graph.http, input)) {
                    is ServerCheck.Result.Ok -> onServer(result.url.toString())
                    is ServerCheck.Result.Failed -> {
                        val message = when (result.problem) {
                            ServerCheck.Problem.INVALID -> resources.getString(R.string.address_invalid)
                            ServerCheck.Problem.INSECURE -> resources.getString(R.string.address_insecure)
                            ServerCheck.Problem.UNREACHABLE -> resources.getString(R.string.address_unreachable, result.host)
                            ServerCheck.Problem.NOT_HOME_ASSISTANT -> resources.getString(R.string.address_not_home_assistant, result.host)
                        }
                        if (fromRow) rowError = input to message else fieldError = message
                    }
                }
            } finally {
                checking = null
            }
        }
    }

    WelcomeContent(
        found = found,
        searching = found.isEmpty() && !failed && !searchedLong,
        address = address,
        checking = checking,
        rowError = rowError,
        fieldError = fieldError,
        onPick = { connect(it, fromRow = true) },
        onConnect = { connect(address.text.toString(), fromRow = false) },
    )
}

/**
 * The welcome apart from discovery and the check, so that each of its states can be looked at. [checking] is the
 * found address being checked, or [TYPED] for the field; [rowError] is a found address and what went wrong with it.
 */
@Composable
fun WelcomeContent(
    found: List<Discovery.Found>,
    searching: Boolean,
    address: TextFieldState,
    checking: String?,
    rowError: Pair<String, String>?,
    fieldError: String?,
    onPick: (String) -> Unit,
    onConnect: () -> Unit,
) {
    val palette = MaluTheme.palette
    val scope = rememberCoroutineScope()
    val button = remember { BringIntoViewRequester() }
    var typing by remember { mutableStateOf(false) }
    // The keyboard must not hide the button: once it has opened, the button is scrolled into view.
    val keyboard = WindowInsets.ime.getBottom(LocalDensity.current)
    LaunchedEffect(typing, keyboard) {
        if (!typing || keyboard == 0) return@LaunchedEffect
        delay(KEYBOARD_SETTLE)
        button.bringIntoView()
    }
    Column(
        Modifier
            .fillMaxSize()
            // Outside the scroll, so that the room it scrolls in ends at the keyboard.
            .imePadding()
            .verticalScroll(rememberScrollState())
            .systemBarsPadding()
            .padding(horizontal = Spacing.screen)
            .padding(top = Spacing.top, bottom = Spacing.section),
        verticalArrangement = Arrangement.spacedBy(Spacing.section),
    ) {
        Image(
            painterResource(R.drawable.brand_mark),
            contentDescription = null,
            colorFilter = ColorFilter.tint(palette.ink),
            modifier = Modifier.size(Sizes.mark),
        )
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
            Text(
                stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.semantics { heading() },
            )
            Text(stringResource(R.string.welcome_message), style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted)
        }
        Box(Modifier.animateContentSize().semantics { liveRegion = LiveRegionMode.Polite }) {
            if (found.isEmpty()) {
                SearchLine(searching)
            } else {
                SettingsGroup(label = stringResource(R.string.welcome_found)) {
                    found.forEach { server ->
                        band {
                            val error = rowError?.takeIf { it.first == server.url }?.second
                            BandRow(
                                title = server.name,
                                state = error ?: server.url.removeSuffix("/"),
                                stateColor = if (error != null) palette.danger else palette.inkMuted,
                                stateLines = if (error != null) ERROR_LINES else 1,
                                glyph = Icons.Home,
                                busy = checking == server.url,
                                enabled = checking == null || checking == server.url,
                                onClick = { onPick(server.url) },
                                onClickLabel = if (error != null) stringResource(R.string.action_try_again) else null,
                            )
                        }
                    }
                }
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.action)) {
            Field(
                state = address,
                label = stringResource(if (found.isEmpty()) R.string.address_label else R.string.address_label_other),
                placeholder = stringResource(R.string.address_placeholder),
                error = fieldError,
                hint = stringResource(R.string.address_hint),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Go,
                    autoCorrectEnabled = false,
                ),
                onKeyboardAction = { onConnect() },
                enabled = checking == null,
                fieldModifier = Modifier
                    .testTag("server-address")
                    .onFocusChanged { typing = it.isFocused },
            )
            PrimaryButton(
                text = stringResource(if (checking == TYPED) R.string.address_checking else R.string.address_continue),
                onClick = {
                    scope.launch { button.bringIntoView() }
                    onConnect()
                },
                enabled = address.text.isNotBlank() && (checking == null || checking == TYPED),
                busy = checking == TYPED,
                modifier = Modifier.fillMaxWidth().bringIntoViewRequester(button).testTag("connect"),
            )
        }
    }
}

/** While the search runs, a spinner where a glyph would be; after it, the plain fact that nothing was found. */
@Composable
private fun SearchLine(searching: Boolean) {
    val palette = MaluTheme.palette
    Row(Modifier.fillMaxWidth().padding(horizontal = Spacing.inset), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(Sizes.glyph), contentAlignment = Alignment.Center) {
            if (searching) {
                CircularProgressIndicator(color = palette.ink, strokeWidth = Sizes.stroke, modifier = Modifier.size(Sizes.spinner))
            } else {
                Icon(Icons.Search, contentDescription = null, tint = palette.inkFaint, modifier = Modifier.size(Sizes.glyph))
            }
        }
        Spacer(Modifier.width(Spacing.glyph))
        Text(
            stringResource(if (searching) R.string.welcome_searching else R.string.welcome_nothing_found),
            style = MaterialTheme.typography.bodyLarge,
            color = palette.inkMuted,
        )
    }
}

/** Stands for the typed address while [WelcomeContent] checks it; no found address looks like this. */
const val TYPED = "typed"

private const val SEARCH_TIME = 8_000L
private const val KEYBOARD_SETTLE = 120L
private const val ERROR_LINES = 3
