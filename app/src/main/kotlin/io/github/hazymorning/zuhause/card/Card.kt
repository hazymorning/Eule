package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.sheet.LocalSheets

/**
 * A card of the favourites or a room grid, drawn by its type's `:design` component. A tap sends through [onSend] with
 * whether the command is a use of its own; a brightness drag sends its steps as no use and its end as one. Its details
 * sheet, the unavailable sheet and the hold confirmation open in [LocalSheets]. Long press does nothing yet (edit mode
 * comes later).
 */
@Composable
fun Card(card: CardUiState, isDisabled: Boolean, onSend: (Command, Boolean) -> Unit, modifier: Modifier = Modifier) {
    val parts =
        CardParts(
            card = card,
            isDisabled = isDisabled,
            onSend = onSend,
            modifier = modifier,
            sheets = LocalSheets.current,
        )
    when (card.type) {
        CardType.Light -> LightCardOf(parts)
        CardType.Switch -> SwitchCardOf(parts)
        CardType.Climate -> ClimateCardOf(parts)
        CardType.Cover -> CoverCardOf(parts)
        CardType.Media -> MediaCardOf(parts)
        CardType.Scene -> SceneCardOf(parts)
        CardType.Sensor -> SensorCardOf(parts)
        CardType.Detector -> DetectorCardOf(parts)
        CardType.Lock -> LockCardOf(parts)
        CardType.Camera -> CameraCardOf(parts)
        CardType.Generic -> GenericCardOf(parts)
    }
}
