package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.TextStyles

/** The small salutation at the top of Home (components 5.1): "Good evening", muted, one line. */
@Composable
public fun Greeting(timeOfDay: TimeOfDay, modifier: Modifier = Modifier) {
    val text =
        stringResource(
            when (timeOfDay) {
                TimeOfDay.Morning -> R.string.home_greeting_morning
                TimeOfDay.Afternoon -> R.string.home_greeting_afternoon
                TimeOfDay.Evening -> R.string.home_greeting_evening
                TimeOfDay.Night -> R.string.home_greeting_night
            },
        )
    Box(modifier.heightIn(min = Sizes.greetingHeight), contentAlignment = Alignment.CenterStart) {
        AppText(text = text, style = TextStyles.body, colour = AppTheme.palette.onSurfaceMuted, maxLines = 1)
    }
}
