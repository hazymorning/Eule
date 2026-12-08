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
 * face has an outline. A round control's disc is [control] on the page and [controlOnSurface] on a face that is on or
 * floats; on a tile that is off, the one control stands raised off it, a small face that is on ([surfaceOn]). A card
 * whose device is on takes [surfaceActive], the accent dimmed to a face. A slider's track is the [track], set into its
 * face by [trackShade] at its upper inside edge and [trackGleam] at its lower one. The inks are [textPrimary],
 * [textSecondary] and [textTertiary], never pure white in the dark theme. The [accent] marks a control that is active,
 * on, chosen or running, and nothing else, [accentPressed] while it is pressed, with [onAccent] for the symbol on it;
 * [warning] marks a real problem only, such as a device that cannot be reached, and [caution] what is worth a look,
 * such as a window open before the rain. Only Home's head has a disc with a colour of its own: the weather's
 * ([weather]), or what is urgent ([urgent]).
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
    public val trackShade: Color,
    public val trackGleam: Color,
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
     * Behind an open sheet: it dims the screens below the sheet, which blur behind it as well, so a light veil is
     * enough. In the dark theme the screens' faces lie close to the sheet's, so it dims them further, near to black.
     */
    public val scrim: Color,
) {
    /** The disc of the weather in Home's head in [tone]. */
    public fun weather(tone: WeatherTone): Color = if (isDark) tone.dark else tone.light

    /** The disc of what Home's head tells at [urgency]. */
    public fun urgent(urgency: Urgency): Color = if (isDark) urgency.dark else urgency.light

    /** The ink of a glyph at [urgency], on its disc: orange for a warning, red for an alarm. */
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
                trackShade = Palette.textPrimaryLight.copy(alpha = TRACK_SHADE_LIGHT),
                trackGleam = Palette.white.copy(alpha = TRACK_GLEAM_LIGHT),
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
                trackShade = Color.Black.copy(alpha = TRACK_SHADE_DARK),
                trackGleam = Palette.white.copy(alpha = TRACK_GLEAM_DARK),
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
            )
        }

        private const val HAIRLINE = 0.08f
        private const val TRACK_SHADE_LIGHT = 0.16f
        private const val TRACK_SHADE_DARK = 0.55f
        private const val TRACK_GLEAM_LIGHT = 0.7f
        private const val TRACK_GLEAM_DARK = 0.05f
        private const val SCRIM_LIGHT = 0.48f
        private const val SCRIM_DARK = 0.74f
    }
}
