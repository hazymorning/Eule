package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.TextStyles
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The card of a sensor (components 3.11): it shows a value and a tap opens its sheet. [value] is a
 * number with its [unit] and Home Assistant's display [precision]; [text] a value that is not a
 * number; both null while Home Assistant has none. A temperature ([isTemperature]) shows as "21.3°".
 */
@Composable
public fun SensorCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    value: Double?,
    text: String?,
    unit: String?,
    precision: Int?,
    isTemperature: Boolean,
    onOpenDetails: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    isUnavailable: Boolean = false,
    isDisabled: Boolean = false,
    interactionSource: MutableInteractionSource? = null,
    isEditing: Boolean = false,
    isHidden: Boolean = false,
    isPickedUp: Boolean = false,
    onMoveEarlier: (() -> Unit)? = null,
    onMoveLater: (() -> Unit)? = null,
    onResize: ((CardSize) -> Unit)? = null,
    onHide: (() -> Unit)? = null,
    onShow: (() -> Unit)? = null,
    onPin: (() -> Unit)? = null,
    onUnpin: (() -> Unit)? = null,
) {
    val edit =
        CardEdit(
            name = name,
            isEditing = isEditing,
            isHidden = isHidden,
            isPickedUp = isPickedUp,
            size = size,
            sizes = smallAndWide,
            onEdit = onEdit,
            onMoveEarlier = onMoveEarlier,
            onMoveLater = onMoveLater,
            onResize = onResize,
            onHide = onHide,
            onShow = onShow,
            onPin = onPin,
            onUnpin = onUnpin,
        )
    val locale = LocalConfiguration.current.locales[0]
    val source = interactionSource ?: remember { MutableInteractionSource() }
    val message = rememberCardMessage()
    val condition = CardCondition(isUnavailable = isUnavailable, isDisabled = isDisabled)
    val drawn = drawnSize(size.atMost(CardSize.Wide))
    val shown =
        value?.let { number ->
            sensorValue(
                value = number,
                unit = unit,
                precision = precision,
                isTemperature = isTemperature,
                locale = locale,
            )
        }
    val colours = rememberCardColours(fill = CardFill.Unlit, condition = condition)
    val unavailable = stringResource(R.string.card_unavailable)
    // The name is the state line; unavailable, it comes first and is cut first: "Carbon dioxide · Not reachable".
    val line =
        when {
            message.text != null -> StateLine(text = message.text.orEmpty())
            condition.isUnavailable -> StateLine(text = unavailable, lead = name)
            else -> StateLine(text = name, isName = true).inRoom(room = room, hasAside = false)
        }
    CardBody(
        size = drawn,
        colours = colours,
        condition = condition,
        interactionSource = source,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state =
            message.text ?: if (condition.isUnavailable) {
                unavailable
            } else {
                spokenValue(
                    shown = shown,
                    unit = unit,
                    text = text,
                )
            },
            role = Role.Button,
            condition = condition,
            isAnnounced = message.text != null,
        ),
        edit = edit,
        modifier =
        modifier.tapInput(
            condition = condition,
            message = message,
            onOpenUnavailable = onOpenUnavailable,
            onEdit = onEdit,
            edit = edit,
            interactionSource = source,
            operation = onOpenDetails,
        ),
    ) {
        CardColumn(
            size = drawn,
            top = {
                CardIcon(
                    icon = icon,
                    image = null,
                    size = drawn,
                    colours = colours,
                    isUnavailable = condition.isUnavailable,
                )
            },
        ) {
            when {
                condition.isUnavailable -> {}

                shown != null -> {
                    SensorValue(number = shown.first, unit = shown.second, colours = colours)
                }

                text != null -> {
                    AppText(text = text, style = TextStyles.strong, colour = { colours.name }, maxLines = 2)
                }

                else -> {
                    AppText(
                        text = Formats.UNKNOWN_NUMBER,
                        style = TextStyles.numeralM,
                        colour = { colours.name },
                        maxLines = 1,
                    )
                }
            }
            CardStateLine(line = line, colours = colours)
        }
    }
}

// "640" in numeralM and "ppm" in support on the same baseline, after a no-break space.
@Composable
private fun SensorValue(number: String, unit: String?, colours: CardColours) {
    Row {
        AppText(
            text = number,
            style = TextStyles.numeralM,
            colour = { colours.name },
            maxLines = 1,
            modifier = Modifier.alignByBaseline(),
        )
        if (unit != null) {
            AppText(
                text = NO_BREAK_SPACE + unit,
                style = TextStyles.support,
                colour = { colours.name },
                maxLines = 1,
                modifier = Modifier.alignByBaseline(),
            )
        }
    }
}

// The number and its unit, apart: a temperature and a percentage carry their sign in the number.
private fun sensorValue(
    value: Double,
    unit: String?,
    precision: Int?,
    isTemperature: Boolean,
    locale: Locale,
): Pair<String, String?> {
    return when {
        isTemperature -> {
            Formats.measuredTemperature(value = value, locale = locale) to null
        }

        unit == PERCENT -> {
            Formats.percentage(value = value.roundToInt(), locale = locale) to null
        }

        else -> {
            val formatted = Formats.valueWithUnit(value = value, unit = unit, precision = precision, locale = locale)
            val number = formatted.substringBefore(NO_BREAK_SPACE)
            number to formatted.substringAfter(NO_BREAK_SPACE, missingDelimiterValue = "").ifEmpty { null }
        }
    }

// "640 parts per million": units TalkBack reads poorly are spoken in words (copy, "Units spoken by TalkBack").
}

@Composable
private fun spokenValue(shown: Pair<String, String?>?, unit: String?, text: String?): String {
    if (shown == null) return text ?: stringResource(R.string.card_unknown)
    val spoken = spokenUnits[shown.second ?: unit]?.let { stringResource(it) } ?: shown.second
    return listOfNotNull(shown.first, spoken).joinToString(separator = " ")
}

private val spokenUnits =
    mapOf(
        "ppm" to R.string.card_unit_ppm_description,
        "kWh" to R.string.card_unit_kwh_description,
        "W" to R.string.card_unit_w_description,
        "lx" to R.string.card_unit_lx_description,
        "µg/m³" to R.string.card_unit_ugm3_description,
        "hPa" to R.string.card_unit_hpa_description,
    )

private const val PERCENT = "%"
private const val NO_BREAK_SPACE = "\u00A0"
