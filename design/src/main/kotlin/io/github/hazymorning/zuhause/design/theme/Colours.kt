package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Every colour of one theme with one accent, by role, named as the owner's colour concept names its tokens. One neutral
 * grey scale serves every face: the page's [bg]; a tile that is off, [surfaceOff], set into the page in the light
 * theme; a tile that is on, [surfaceOn], white in light and lit up in dark, where it may be lighter than the [nav]; a
 * room without a picture, [surfaceCard]; what lies over the content, [nav]: the navigation, sheets and menus, lighter
 * than the page in either theme; and the docked player over the navigation, [dock], a shade off it, through which what
 * scrolls under it shows blurred ([Alphas.dock]). In the light theme a face that is on also casts a faint [shadow]; no
 * face has an outline. A control's face is [control] on the page and [controlOnSurface] on a face that is on or floats;
 * on a tile that is off, the one control stands raised off it, a small face that is on ([surfaceOn]). A card whose
 * device is on takes [surfaceActive], the accent dimmed to a face. A slider's track is the [track], flat on its face.
 * The inks are [textPrimary], [textSecondary] and [textTertiary], never pure white in the dark theme. The [accent]
 * marks a control that is active, on, chosen or running, and nothing else, [accentPressed] while it is pressed, with
 * [onAccent] for the symbol on it; [warning] marks a real problem only, such as a device that cannot be reached, and
 * [caution] what is worth a look, such as a window open before the rain. Only Home's head has an icon with a colour of
 * its own: the weather's ([weather]), or what is urgent ([urgent]).
 */
@Immutable
public data class Colours(
    public val isDark: Boolean,
    public val bg: Color,
    public val surfaceOff: Color,
    public val surfaceOn: Color,
    public val surfaceCard: Color,
    public val surfaceActive: Color,
    public val nav: Color,
    public val dock: Color,
    public val control: Color,
    public val controlOnSurface: Color,
    public val track: Color,
    public val textPrimary: Color,
    public val textSecondary: Color,
    public val textTertiary: Color,
    public val accent: Color,
    public val accentPressed: Color,
    public val onAccent: Color,
    public val warning: Color,
    public val caution: Color,
    /** A line between the rows of a list or the lines of a graph: the primary ink, faint. */
    public val hairline: Color,
    /** What a face that is on casts in the light theme. */
    public val shadow: Color,
    /**
     * Behind an open sheet: it dims the screens below the sheet, which blur behind it as well, so dimming them a
     * little is enough. In the dark theme the screens' faces lie close to the sheet's, so it dims them further, near
     * to black.
     */
    public val scrim: Color,
    /**
     * The card behind a sheet, whose foot alone shows under it, with the sheet's way out on it: the sheet's own tone,
     * all but clear, a veil over the dimmed screens, which show through it.
     */
    public val veil: Color,
    /**
     * The words on the [veil]: the primary ink in the light theme, as the screens under it are dimmed to a middle grey
     * there, on which the secondary would read faint; the secondary in the dark theme, where they lie near to black.
     */
    public val onVeil: Color,
) {
    /** The face of the weather's icon in Home's head in [tone]. */
    public fun weather(tone: WeatherTone): Color = if (isDark) tone.dark else tone.light

    /** The face of the icon of what Home's head tells at [urgency]. */
    public fun urgent(urgency: Urgency): Color = if (isDark) urgency.dark else urgency.light

    /** The ink of a glyph at [urgency], on its face: orange for a warning, red for an alarm. */
    public fun urgentInk(urgency: Urgency): Color =
        when (urgency) {
            Urgency.Warning -> caution
            Urgency.Critical -> warning
        }

    public companion object {
        public fun forTheme(isDark: Boolean, accent: Accent): Colours = if (isDark) dark(accent) else light(accent)

        private fun light(accent: Accent): Colours {
            val shades = accent.shades()
            return Colours(
                isDark = false,
                bg = Palette.bgLight,
                surfaceOff = Palette.surfaceOffLight,
                surfaceOn = Palette.surfaceOnLight,
                surfaceCard = Palette.surfaceCardLight,
                surfaceActive = shades.lightFace,
                nav = Palette.navLight,
                dock = Palette.bgLight,
                control = Palette.controlLight,
                controlOnSurface = Palette.controlOnSurfaceLight,
                track = Palette.trackLight,
                textPrimary = Palette.textPrimaryLight,
                textSecondary = Palette.textSecondaryLight,
                textTertiary = Palette.textTertiaryLight,
                accent = shades.light,
                accentPressed = shades.lightPressed,
                onAccent = shades.onLight,
                warning = Palette.warningLight,
                caution = Palette.cautionLight,
                hairline = Palette.textPrimaryLight.copy(alpha = HAIRLINE),
                shadow = Palette.textPrimaryLight,
                scrim = Palette.bgDark.copy(alpha = SCRIM_LIGHT),
                veil = Palette.navLight.copy(alpha = VEIL_LIGHT),
                onVeil = Palette.textPrimaryLight,
            )
        }

        private fun dark(accent: Accent): Colours {
            val shades = accent.shades()
            return Colours(
                isDark = true,
                bg = Palette.bgDark,
                surfaceOff = Palette.surfaceOffDark,
                surfaceOn = Palette.surfaceOnDark,
                surfaceCard = Palette.surfaceCardDark,
                surfaceActive = shades.darkFace,
                nav = Palette.navDark,
                dock = Palette.surfaceOnDark,
                control = Palette.controlDark,
                controlOnSurface = Palette.controlOnSurfaceDark,
                track = Palette.trackDark,
                textPrimary = Palette.textPrimaryDark,
                textSecondary = Palette.textSecondaryDark,
                textTertiary = Palette.textTertiaryDark,
                accent = shades.dark,
                accentPressed = shades.darkPressed,
                onAccent = shades.onDark,
                warning = Palette.warningDark,
                caution = Palette.cautionDark,
                hairline = Palette.textPrimaryDark.copy(alpha = HAIRLINE),
                shadow = Color.Black,
                scrim = Color.Black.copy(alpha = SCRIM_DARK),
                veil = Palette.navDark.copy(alpha = VEIL_DARK),
                onVeil = Palette.textSecondaryDark,
            )
        }

        private const val HAIRLINE = 0.08f
        private const val SCRIM_LIGHT = 0.48f
        private const val SCRIM_DARK = 0.74f
        private const val VEIL_LIGHT = 0.32f
        private const val VEIL_DARK = 0.5f
    }
}
