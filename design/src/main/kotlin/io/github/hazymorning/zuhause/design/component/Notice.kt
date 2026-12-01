package io.github.hazymorning.zuhause.design.component

import android.text.format.DateFormat
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.bodySpec
import java.time.LocalTime

/**
 * The connection notice (components 5.5): one discreet line while the connection is not Connected,
 * in the greeting's slot on Home and in the top bar elsewhere. "as of 18:32" is the value of a lead
 * and value, so it takes a second line rather than being cut. It covers and moves nothing, and it is
 * announced politely.
 */
@Composable
public fun Notice(connection: ConnectionNotice, modifier: Modifier = Modifier) {
    val lead =
        when (connection) {
            ConnectionNotice.Starting -> R.string.connection_notice_starting
            ConnectionNotice.Reconnecting -> R.string.connection_notice_reconnecting
            is ConnectionNotice.Unreachable -> R.string.connection_notice_unreachable
            is ConnectionNotice.Offline -> R.string.connection_notice_offline
            is ConnectionNotice.HomeOnly -> R.string.connection_notice_home_only
        }
    val lastKnown =
        when (connection) {
            ConnectionNotice.Starting, ConnectionNotice.Reconnecting -> null
            is ConnectionNotice.Unreachable -> connection.asOf
            is ConnectionNotice.Offline -> connection.asOf
            is ConnectionNotice.HomeOnly -> connection.asOf
        }
    val icon =
        when (connection) {
            ConnectionNotice.Starting, ConnectionNotice.Reconnecting -> null
            is ConnectionNotice.Unreachable -> R.drawable.icon_server_unreachable
            is ConnectionNotice.Offline -> R.drawable.icon_no_network
            is ConnectionNotice.HomeOnly -> R.drawable.icon_home_network
        }
    val colour = AppTheme.palette.onSurface
    Row(
        modifier
            .heightIn(min = Sizes.greetingHeight)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon == null) {
            PendingRing(colour = { colour })
        } else {
            Icon(icon = icon, size = lineIconSize(IconSizes.inline, bodySpec), colour = colour, description = null)
        }
        NoticeText(
            lead = stringResource(lead),
            value = lastKnown?.let { stringResource(R.string.connection_notice_as_of, asOf(it)) },
            colour = colour,
            modifier = Modifier.weight(1f, fill = false),
        )
    }
}

// The lead wraps and is never cut; "as of 18:32" follows it on its last line when it fits there
// whole, else it takes a line of its own, without the separator (components 5.5).
@Composable
private fun NoticeText(lead: String, value: String?, colour: Color, modifier: Modifier = Modifier) {
    val measurer = rememberTextMeasurer()
    val style = TextStyles.body
    BoxWithConstraints(modifier) {
        val joined = value?.let { lead + Formats.SEPARATOR + it }
        val width = constraints.maxWidth
        val sharesLine =
            joined != null &&
                remember(joined, width, style, measurer) {
                    val layout = measurer.measure(joined, style, constraints = Constraints(maxWidth = width))
                    layout.getLineForOffset(lead.length) == layout.lineCount - 1
                }
        Column {
            if (joined != null && sharesLine) {
                AppText(text = joined, style = TextStyles.body, colour = colour)
            } else {
                AppText(text = lead, style = TextStyles.body, colour = colour)
                if (value != null) AppText(text = value, style = TextStyles.body, colour = colour)
            }
        }
    }
}

/**
 * The update notice (components 5.5): on Home only, in the greeting's slot, while update [version]
 * is ready and needs the user. A tap opens Settings at its update section; the slot is a touch
 * target high.
 */
@Composable
public fun UpdateNotice(
    version: String,
    onOpenUpdate: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val palette = AppTheme.palette
    val description = stringResource(R.string.update_notice_description, version)
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressFraction(interactionSource)
    val iconSize = lineIconSize(IconSizes.inline, bodySpec)
    Row(
        modifier
            .heightIn(min = Sizes.updateNoticeHeight)
            .touchTargetOutline()
            .tappable(onTap = onOpenUpdate, onTapLabel = null, onEdit = onEdit, interactionSource = interactionSource)
            .clearAndSetSemantics { contentDescription = description },
        horizontalArrangement = Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon = R.drawable.icon_update, size = iconSize, colour = palette.onSurface, description = null)
        AppText(
            text = stringResource(R.string.update_notice, version),
            style = TextStyles.body,
            colour = { lerp(start = palette.onSurface, stop = palette.onSurfaceMuted, fraction = pressed()) },
            modifier = Modifier.weight(1f, fill = false),
        )
        Icon(icon = R.drawable.icon_chevron, size = iconSize, colour = palette.onSurfaceMuted, description = null)
    }
}

// "18:32", or "6:32 pm" when the phone is set to 12-hour time.
@Composable
private fun asOf(time: LocalTime): String =
    Formats.timeOfDay(
        time = time,
        locale = LocalConfiguration.current.locales[0],
        is24Hour = DateFormat.is24HourFormat(LocalContext.current),
    )
