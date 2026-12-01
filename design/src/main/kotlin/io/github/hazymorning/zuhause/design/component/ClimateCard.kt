package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import java.util.Locale

/**
 * The card of a thermostat or air conditioner (components 3.7). A tap opens its sheet. [current] is
 * the measured temperature, [target] the set one, and [targetHigh] the upper end of a range in
 * auto mode. While pending, [activity] and [target] are the command's expectation.
 */
@Composable
public fun ClimateCard(
    name: String,
    size: CardSize,
    activity: ClimateActivity,
    current: Double?,
    target: Double?,
    targetHigh: Double?,
    onOpenDetails: () -> Unit,
    onWarmer: () -> Unit,
    onCooler: () -> Unit,
    onOpenUnavailable: () -> Unit,
    onEdit: (() -> Unit)?,
    modifier: Modifier = Modifier,
    room: String? = null,
    image: ImageBitmap? = null,
    isPending: Boolean = false,
    isError: Boolean = false,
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
            sizes = CardSize.entries,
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
    val condition =
        CardCondition(
            isUnavailable = isUnavailable,
            isDisabled = isDisabled,
            isError = isError,
            isPending = isPending,
        )
    val drawn = drawnSize(size)
    val setTo = target?.let { low -> setText(low = low, high = targetHigh, locale = locale) }
    val line = climateLine(activity = activity, setTo = setTo, isShort = drawn == CardSize.Large, condition = condition)
    val aside =
        current?.takeUnless { condition.isUnavailable }?.let { now ->
            Formats.measuredTemperature(
                value = now,
                locale = locale,
            )
        }
    val isLit = activity in litActivities
    ErrorHaptic(condition.isError)
    ControlCard(
        name = name,
        icon = climateIcon(activity),
        size = drawn,
        colours = rememberCardColours(fill = if (isLit) CardFill.Lit else CardFill.Unlit, condition = condition),
        condition = condition,
        line = line.shown(message = message, room = room),
        interactionSource = source,
        semantics =
        cardSemantics(
            name = name,
            room = room,
            state =
            message.text ?: climateSpokenState(
                current = current,
                activity = activity,
                target = target,
                line = line,
            ),
            role = Role.Button,
            condition = condition,
            isAnnounced = message.text != null,
            actions =
            listOf(
                CustomAccessibilityAction(
                    stringResource(R.string.card_warmer_action),
                ) {
                    onWarmer()
                    true
                },
                CustomAccessibilityAction(
                    stringResource(R.string.card_cooler_action),
                ) {
                    onCooler()
                    true
                },
            ),
        ),
        onEdit = onEdit,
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
        image = image,
        aside = aside,
        valueLine =
        setTo.takeIf {
            drawn == CardSize.Large &&
                activity != ClimateActivity.Off &&
                !condition.isUnavailable
        },
    )
}

private val litActivities =
    setOf(
        ClimateActivity.Heating,
        ClimateActivity.Cooling,
        ClimateActivity.Drying,
        ClimateActivity.Fan,
    )

private fun climateIcon(activity: ClimateActivity): Int =
    when (activity) {
        ClimateActivity.Heating -> R.drawable.icon_heating
        ClimateActivity.Cooling -> R.drawable.icon_cooling
        ClimateActivity.Drying, ClimateActivity.Fan -> R.drawable.icon_fan
        ClimateActivity.Idle, ClimateActivity.Off -> R.drawable.icon_thermostat
    }

/** "21°", or a range "20–24°" in auto mode. */
@Composable
internal fun setText(low: Double, high: Double?, locale: Locale): String =
    if (high == null) {
        Formats.setTemperature(value = low, locale = locale)
    } else {
        stringResource(
            R.string.card_climate_range,
            Formats.setTemperature(value = low, locale = locale).removeSuffix(DEGREE),
            Formats.setTemperature(value = high, locale = locale),
        )
    }

// A large card shows the target as a numeral of its own and a short state line under it.
@Composable
private fun climateLine(
    activity: ClimateActivity,
    setTo: String?,
    isShort: Boolean,
    condition: CardCondition,
): StateLine =
    when {
        condition.isUnavailable -> {
            StateLine(text = stringResource(R.string.card_unavailable))
        }

        condition.isError -> {
            StateLine(text = stringResource(R.string.card_error), isError = true)
        }

        else -> {
            StateLine(
                text = activityText(activity = activity, setTo = setTo.takeUnless { isShort }),
                isPending = condition.isPending,
            )
        }
    }

@Composable
private fun activityText(activity: ClimateActivity, setTo: String?): String =
    when (activity) {
        ClimateActivity.Heating -> {
            setTo?.let { temperature ->
                stringResource(
                    R.string.card_climate_heating,
                    temperature,
                )
            } ?: stringResource(R.string.card_climate_heating_short)
        }

        ClimateActivity.Cooling -> {
            setTo?.let { temperature ->
                stringResource(
                    R.string.card_climate_cooling,
                    temperature,
                )
            } ?: stringResource(R.string.card_climate_cooling_short)
        }

        ClimateActivity.Idle -> {
            setTo?.let { temperature ->
                stringResource(
                    R.string.card_climate_set,
                    temperature,
                )
            } ?: stringResource(R.string.card_climate_set_short)
        }

        ClimateActivity.Drying -> {
            stringResource(R.string.card_climate_drying)
        }

        ClimateActivity.Fan -> {
            stringResource(R.string.card_climate_fan)
        }

        ClimateActivity.Off -> {
            stringResource(R.string.card_off)
        }
    }

// "20.6 degrees, heating to 21 degrees" (components 3.7).
@Composable
private fun climateSpokenState(current: Double?, activity: ClimateActivity, target: Double?, line: StateLine): String {
    val locale = LocalConfiguration.current.locales[0]
    val now =
        current?.let { now ->
            stringResource(
                R.string.card_degrees_description,
                Formats.measuredTemperature(value = now, locale = locale).removeSuffix(DEGREE),
            )
        }
    val state =
        if (line.isPlain) {
            activityText(
                activity = activity,
                setTo =
                target?.let { set ->
                    stringResource(
                        R.string.card_degrees_description,
                        Formats.setTemperature(value = set, locale = locale).removeSuffix(DEGREE),
                    )
                },
            )
        } else {
            line.text
        }
    return now?.let { stringResource(R.string.card_description, it, state) } ?: state
}

private const val DEGREE = "°"
