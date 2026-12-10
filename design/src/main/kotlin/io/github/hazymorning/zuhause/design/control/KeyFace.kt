package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.github.hazymorning.zuhause.design.settings.LocalIsInGroup
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The face of a key that does something, by the app's one rule of colour: the accent while it is lit ([isOn]), as the
 * key that does what a sheet or a screen is there for is, or one whose device is on, open or running, as the card of
 * what it switches shows it; else a control's face. The accent is always the same, never dimmed for a key.
 */
@Composable
@ReadOnlyComposable
internal fun keyFace(isOn: Boolean): Color = if (isOn) Zuhause.colours.accent else Zuhause.controlFace

/** What is drawn on a key's face ([keyFace]): its words, its glyph, its turning ring. */
@Composable
@ReadOnlyComposable
internal fun keyInk(isOn: Boolean): Color = if (isOn) Zuhause.colours.onAccent else Zuhause.colours.textPrimary

/**
 * What a control lies on where it stands, such as a slider's bar: a control's face
 * ([Zuhause.controlFace]), the one face of every control; in a group on a sheet, whose rows lie on that face already,
 * the sheet's own tone, so that the control stands out of its row as if cut into it, without a tone of its own.
 */
internal val controlGround: Color
    @Composable @ReadOnlyComposable
    get() = if (LocalIsInGroup.current && Zuhause.isOnSurface) Zuhause.colours.nav else Zuhause.controlFace
