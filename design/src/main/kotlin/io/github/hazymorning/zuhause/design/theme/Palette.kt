package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color

/** The reference's colour values, named once; the themes and tones are built from these. */
internal object Palette {
    // Three values sit a step darker than the reference's (#676259, #B35238, #9E5A40) so that their
    // text meets WCAG AA on the room washes, the warning surface and the clay accent's soft chips.
    val inkLight = Color(0xFF1C1B19)
    val inkMutedLight = Color(0xFF615C53)
    val canvasLight = Color(0xFFF3F0EA)
    val surfaceLight = Color(0xFFFCFBF9)
    val surfaceMutedLight = Color(0xFFE8E3DA)
    val warningLight = Color(0xFFAB4D34)
    val warningSurfaceLight = Color(0xFFF7EFEA)
    val weatherStartLight = Color(0xFFE2EBF0)
    val weatherEndLight = Color(0xFFD2E0E9)

    val inkDark = Color(0xFFF4F1EC)
    val inkMutedDark = Color(0xFF9F988D)
    val canvasDark = Color(0xFF151412)
    val surfaceDark = Color(0xFF252320)
    val surfaceMutedDark = Color(0xFF1E1D1A)
    val barDark = Color(0xFF181715)
    val warningDark = Color(0xFFD6765C)
    val warningSurfaceDark = Color(0xFF2A1F1B)
    val weatherStartDark = Color(0xFF242E36)
    val weatherEndDark = Color(0xFF1A232B)

    val warmWhite = Color(0xFFFAF8F4)

    val mossLight = Color(0xFF4A6855)
    val onMossLight = Color(0xFFF8FAF8)
    val mossDark = Color(0xFF7EA58B)
    val bronzeLight = Color(0xFF8A5A2B)
    val bronzeDark = Color(0xFFC6925D)
    val fjordLight = Color(0xFF486073)
    val onFjordLight = Color(0xFFF7F9FB)
    val fjordDark = Color(0xFF82A0B8)
    val clayLight = Color(0xFF92533A)
    val onClayLight = Color(0xFFFAF7F5)
    val clayDark = Color(0xFFD0886D)

    val sandStart = Color(0xFFDFD4C4)
    val sand = Color(0xFFF4F0E9)
    val sandStartDark = Color(0xFF2E2821)
    val sandDark = Color(0xFF191715)
    val oatStart = Color(0xFFDCE0D5)
    val oat = Color(0xFFF3F2EC)
    val oatStartDark = Color(0xFF292B24)
    val oatDark = Color(0xFF171715)
    val mistStart = Color(0xFFCFD6DC)
    val mist = Color(0xFFEFF1F2)
    val mistStartDark = Color(0xFF242A30)
    val mistDark = Color(0xFF151719)
    val birchStart = Color(0xFFCED8CC)
    val birch = Color(0xFFEFF2EE)
    val birchStartDark = Color(0xFF232B24)
    val birchDark = Color(0xFF151816)
    val linenStart = Color(0xFFDDD5C9)
    val linen = Color(0xFFF4F1EC)
    val linenStartDark = Color(0xFF2B2720)
    val linenDark = Color(0xFF181715)
    val clayToneStart = Color(0xFFE0D3CA)
    val clayTone = Color(0xFFF4EFEB)
    val clayToneStartDark = Color(0xFF2F2721)
    val clayToneDark = Color(0xFF191614)
}
