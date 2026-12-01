package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R

/** What a tap on the weather opens in edit mode (components 7.20): Hide weather or Show weather. */
@Composable
public fun WeatherEditSheet(isHidden: Boolean, onHide: () -> Unit, onShow: () -> Unit, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth()) {
        SheetHead(
            icon = R.drawable.icon_weather_partly_cloudy,
            name = stringResource(R.string.edit_weather),
            subLine = null,
        )
        QuietButton(
            text = stringResource(if (isHidden) R.string.edit_show_weather else R.string.edit_hide_weather),
            onTap = if (isHidden) onShow else onHide,
            icon = if (isHidden) R.drawable.icon_show else R.drawable.icon_hide,
            modifier = Modifier.fillMaxWidth(),
            haptic = Haptics.undo,
        )
    }
}
