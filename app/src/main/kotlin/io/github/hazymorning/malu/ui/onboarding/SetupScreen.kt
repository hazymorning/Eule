package io.github.hazymorning.malu.ui.onboarding

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.Setup
import io.github.hazymorning.malu.ui.StateMessage
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme

/** Shown once, while the examples are made from the user's entities. */
@Composable
fun SetupScreen(graph: AppGraph, setup: Setup) {
    Surface(Modifier.fillMaxSize().testTag("setup"), color = MaluTheme.palette.canvas) {
        if (setup == Setup.Failed) {
            StateMessage(
                title = stringResource(R.string.setup_failed),
                message = stringResource(R.string.setup_failed_message),
                icon = Icons.Offline,
                action = stringResource(R.string.action_try_again) to graph::runSetup,
                secondary = stringResource(R.string.setup_skip) to graph::skipSetup,
            )
        } else {
            StateMessage(
                title = stringResource(R.string.setup_running),
                message = stringResource(R.string.setup_running_message),
                loading = true,
            )
        }
    }
}
