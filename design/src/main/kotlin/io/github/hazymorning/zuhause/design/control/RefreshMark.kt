package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.state.HALF_TURN
import io.github.hazymorning.zuhause.design.state.markTurn
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The mark a pull to refresh shows above a page: the app's own mark, small and in the secondary ink, which fades in
 * and turns with the pull ([progress], from 0 to 1 where a release refreshes), and turns on by itself while the page
 * loads ([isTurning]), as the mark does wherever the app is at work.
 */
@Composable
public fun RefreshMark(progress: () -> Float, isTurning: Boolean, modifier: Modifier = Modifier) {
    val turn by markTurn(isTurning)
    Image(
        painter = painterResource(R.drawable.brand_mark),
        contentDescription = null,
        colorFilter = ColorFilter.tint(Zuhause.colours.textSecondary),
        modifier =
        modifier.size(Sizes.refreshMark).graphicsLayer {
            val pulled = progress().coerceIn(0f, 1f)
            alpha = if (isTurning) 1f else pulled
            rotationZ = if (isTurning) turn else pulled * HALF_TURN
        },
    )
}
