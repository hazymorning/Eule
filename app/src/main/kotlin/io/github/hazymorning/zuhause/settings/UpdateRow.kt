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
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.update.InstallPath
import io.github.hazymorning.zuhause.update.UpdateError
import io.github.hazymorning.zuhause.update.UpdatePhase
import io.github.hazymorning.zuhause.update.UpdateState

/**
 * The app's version and its update in one row, as the rows around it are: the app's name and version in bold, under
 * it what the update does from checking to installing, and at the end the tap it waits for, "Check" while it rests.
 */
@Composable
fun UpdateRow(update: UpdateState, actions: UpdateActions) {
    val phase = update.phase
    val title = stringResource(R.string.settings_version_value, stringResource(R.string.app_name), update.version)
    val context = LocalContext.current
    val size = { bytes: Long -> Formatter.formatShortFileSize(context, bytes) }
    val link = { text: Int, onTap: () -> Unit -> @Composable { TextLink(text = stringResource(text), onTap = onTap) } }
    when (phase) {
        UpdatePhase.UpToDate -> {
            ListRow(title = title, action = link(R.string.settings_check, actions.fetch))
        }

        UpdatePhase.Checking -> {
            ListRow(title = title, detail = stringResource(R.string.update_checking))
        }

        is UpdatePhase.Available -> {
            ListRow(
                title = title,
                detail = stringResource(R.string.update_status_available, phase.versionName, size(phase.size)),
                action = link(R.string.update_action_download, actions.fetch),
            )
        }

        is UpdatePhase.Downloading -> {
            val percent = Formats.percentage(percentOf(phase.fraction), LocalConfiguration.current.locales[0])
            ListRow(
                title = title,
                detail = stringResource(R.string.update_status_downloading, phase.versionName),
                action = { Text(text = percent, style = Zuhause.type.body, colour = Zuhause.colours.textPrimary) },
            )
        }

        is UpdatePhase.Ready -> {
            Ready(title, phase, actions)
        }

        is UpdatePhase.Installing -> {
            ListRow(title = title, detail = stringResource(R.string.update_installing))
        }

        is UpdatePhase.Installed -> {
            ListRow(title = title, detail = stringResource(R.string.update_status_installed, phase.versionName))
        }

        is UpdatePhase.Failed -> {
            ListRow(
                title = title,
                detail = stringResource(errorText(phase.error)),
                action = link(R.string.settings_check, actions.fetch),
            )
        }
    }
}

@Composable
private fun Ready(title: String, phase: UpdatePhase.Ready, actions: UpdateActions) {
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
    ListRow(title = title, detail = detail, action = { TextLink(text = stringResource(action), onTap = onTap) })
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
