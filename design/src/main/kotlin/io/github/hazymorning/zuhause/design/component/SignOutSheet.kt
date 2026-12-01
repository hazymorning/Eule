package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles

/** Sign out of [homeName] (components 7.23): what it means, Sign out and Cancel. */
@Composable
public fun SignOutSheet(homeName: String, onSignOut: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        SheetHead(
            icon = R.drawable.icon_sign_out,
            name = homeName,
            subLine = null,
            format = stringResource(R.string.settings_sign_out_heading, NAME_SLOT),
        )
        AppText(
            text = stringResource(R.string.settings_sign_out_body),
            style = TextStyles.body,
            colour = AppTheme.palette.onSurface,
            modifier = Modifier.fillMaxWidth(),
        )
        MainButton(
            text = stringResource(R.string.settings_sign_out),
            onTap = onSignOut,
            modifier = Modifier.fillMaxWidth().padding(top = Spacing.s6),
            isLarge = true,
        )
        CancelButton(onCancel = onCancel)
    }
}
