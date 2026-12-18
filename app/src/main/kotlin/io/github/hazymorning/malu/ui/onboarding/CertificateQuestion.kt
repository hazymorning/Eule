package io.github.hazymorning.malu.ui.onboarding

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ha.ServerTrust
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.theme.CodeStyle
import java.security.cert.X509Certificate

/** Asks whether to trust the server's own [certificate] at [host], by the fingerprint the server shows too. */
@Composable
fun CertificateQuestion(host: String, certificate: X509Certificate, onTrust: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.certificate_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.paragraph)) {
                Text(stringResource(R.string.certificate_message, host))
                Text(ServerTrust.fingerprint(certificate), style = CodeStyle)
            }
        },
        confirmButton = { QuietButton(stringResource(R.string.certificate_trust), onTrust) },
        dismissButton = { QuietButton(stringResource(R.string.action_cancel), onDismiss) },
    )
}
