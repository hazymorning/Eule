package io.github.hazymorning.zuhause.settings

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.UpdateRow
import io.github.hazymorning.zuhause.design.component.ValueRow
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

/** The update section of Settings (screens 9.2, update decision S7): the version row, then the update row. */
@Composable
fun UpdateSection(update: UpdateState, actions: UpdateActions, modifier: Modifier = Modifier) {
    SectionHeading(text = stringResource(R.string.settings_update), modifier = modifier)
    ValueRow(name = stringResource(R.string.settings_version), value = update.version)
    when (val phase = update.phase) {
        UpdatePhase.UpToDate -> {
            UpdateRow(text = stringResource(R.string.update_status_up_to_date))
        }

        is UpdatePhase.Available -> {
            UpdateRow(
                text =
                stringResource(
                    R.string.update_status_available,
                    phase.versionName,
                    Formatter.formatShortFileSize(LocalContext.current, phase.size),
                ),
                action = stringResource(R.string.update_action_download),
                onAction = actions.download,
            )
        }

        is UpdatePhase.Downloading -> {
            val context = LocalContext.current
            val done = (phase.size * phase.fraction).toLong()
            UpdateRow(
                text = stringResource(R.string.update_status_downloading, phase.versionName),
                progress = phase.fraction,
                progressText =
                stringResource(
                    R.string.update_progress,
                    Formatter.formatShortFileSize(context, done),
                    Formatter.formatShortFileSize(context, phase.size),
                ),
            )
        }

        is UpdatePhase.Ready -> {
            Ready(phase, actions)
        }

        is UpdatePhase.Installed -> {
            UpdateRow(text = stringResource(R.string.update_status_installed, phase.versionName))
        }

        is UpdatePhase.Failed -> {
            UpdateRow(text = stringResource(errorText(phase.error)), isFailed = true)
        }
    }
}

@Composable
private fun Ready(phase: UpdatePhase.Ready, actions: UpdateActions) {
    val appName = stringResource(R.string.app_name)
    when (phase.path) {
        InstallPath.Silent -> {
            UpdateRow(
                text = stringResource(R.string.update_status_ready_on_leave, phase.versionName),
                note = stringResource(R.string.update_action_now_closes, appName),
                action = stringResource(R.string.update_action_now),
                onAction = actions.install,
            )
        }

        InstallPath.NeedsAllow -> {
            UpdateRow(
                text = stringResource(R.string.update_status_ready_allow, phase.versionName, appName),
                action = stringResource(R.string.update_action_allow),
                onAction = actions.allow,
            )
        }

        InstallPath.SystemDialog -> {
            UpdateRow(
                text = stringResource(R.string.update_status_ready, phase.versionName),
                action = stringResource(R.string.update_action_install),
                onAction = actions.install,
            )
        }
    }
}

private fun errorText(error: UpdateError): Int =
    when (error) {
        UpdateError.Unreachable -> R.string.update_error_unreachable
        UpdateError.NoSpace -> R.string.update_error_no_space
        UpdateError.Damaged -> R.string.update_error_damaged
        UpdateError.Foreign -> R.string.update_error_foreign
        UpdateError.InstallFailed -> R.string.update_error_install_failed
        UpdateError.Blocked -> R.string.update_error_blocked
    }
