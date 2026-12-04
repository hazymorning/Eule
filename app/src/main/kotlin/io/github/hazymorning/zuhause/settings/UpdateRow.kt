package io.github.hazymorning.zuhause.settings

import android.text.format.Formatter
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

/**
 * The app's version and its update in one row: the app's name and version, with "Check" as a link, then from checking
 * to installing what the update does and the tap it waits for.
 */
@Composable
fun UpdateRow(update: UpdateState, actions: UpdateActions) {
    val phase = update.phase
    val label = stringResource(R.string.settings_version_value, stringResource(R.string.app_name), update.version)
    val context = LocalContext.current
    val size = { bytes: Long -> Formatter.formatShortFileSize(context, bytes) }
    val action = { text: Int, onTap: () -> Unit -> @Composable { TextLink(text = stringResource(text), onTap = onTap) } }
    when (phase) {
        UpdatePhase.UpToDate -> {
            SettingsRow(label = label, content = action(R.string.settings_check, actions.fetch))
        }

        UpdatePhase.Checking -> {
            SettingsRow(label = label, value = stringResource(R.string.update_checking))
        }

        is UpdatePhase.Available -> {
            SettingsRow(
                label = label,
                detail = stringResource(R.string.update_status_available, phase.versionName, size(phase.size)),
                content = action(R.string.update_action_download, actions.fetch),
            )
        }

        is UpdatePhase.Downloading -> {
            val percent = Formats.percentage(percentOf(phase.fraction), LocalConfiguration.current.locales[0])
            SettingsRow(
                label = label,
                detail = stringResource(R.string.update_status_downloading, phase.versionName),
                value = percent,
            )
        }

        is UpdatePhase.Ready -> {
            Ready(label, phase, actions)
        }

        is UpdatePhase.Installing -> {
            SettingsRow(label = label, value = stringResource(R.string.update_installing))
        }

        is UpdatePhase.Installed -> {
            SettingsRow(label = label, value = stringResource(R.string.update_status_installed, phase.versionName))
        }

        is UpdatePhase.Failed -> {
            SettingsRow(
                label = label,
                detail = stringResource(errorText(phase.error)),
                content = action(R.string.settings_check, actions.fetch),
            )
        }
    }
}

@Composable
private fun Ready(label: String, phase: UpdatePhase.Ready, actions: UpdateActions) {
    val appName = stringResource(R.string.app_name)
    val (detail, action, onTap) =
        when (phase.path) {
            InstallPath.Silent -> {
                Triple(
                    stringResource(R.string.update_status_ready_on_leave, phase.versionName),
                    R.string.update_action_now,
                    actions.install,
                )
            }

            InstallPath.NeedsAllow -> {
                Triple(
                    stringResource(R.string.update_status_ready_allow, phase.versionName, appName),
                    R.string.update_action_allow,
                    actions.allow,
                )
            }

            InstallPath.SystemDialog -> {
                Triple(
                    stringResource(R.string.update_status_ready, phase.versionName),
                    R.string.update_action_install,
                    actions.install,
                )
            }
        }
    SettingsRow(label = label, detail = detail) { TextLink(text = stringResource(action), onTap = onTap) }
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
