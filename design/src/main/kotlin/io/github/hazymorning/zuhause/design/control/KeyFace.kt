package io.github.hazymorning.zuhause.design.control

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The face of a key that does something, by the app's one rule of colour: the accent while what the key switches is
 * on, open or running ([isOn]), as the card of what it switches shows it, else a control's face, whatever the key's
 * weight. A key is never filled to stand out as the main one: the accent is the primary ink until the user picks a
 * colour ([io.github.hazymorning.zuhause.design.theme.Accent.Neutral]), so a filled key reads as one that is on.
 */
@Composable
@ReadOnlyComposable
internal fun keyFace(isOn: Boolean): Color = if (isOn) Zuhause.colours.accent else Zuhause.controlFace

/** What is drawn on a key's face ([keyFace]): its words, its glyph, its turning ring. */
@Composable
@ReadOnlyComposable
internal fun keyInk(isOn: Boolean): Color = if (isOn) Zuhause.colours.onAccent else Zuhause.colours.textPrimary
