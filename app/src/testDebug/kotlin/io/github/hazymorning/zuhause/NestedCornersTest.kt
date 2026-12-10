package io.github.hazymorning.zuhause

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.theme.Corners
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every corner nested in the one around it, as the screens are built of the kit's own parts, with nothing told where
 * it lies: on the page a surface has a card's corner and a control a control's; in a sheet a block, such as a group of
 * rows, and a control alike are half as round as the sheet, as its margin is wide beside the sheet's corner, so that
 * a slider over a group shares its corner; and in such a group a control is half as round as the group. Neither the
 * sheet nor the group says how round what it holds is: each hands on its own corner, and what it holds takes its
 * corner from that.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w448dp-h997dp-xxhdpi")
class NestedCornersTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun everyCornerIsNestedInTheOneAroundIt() {
        val seen = mutableMapOf<String, Pair<Dp, Dp>>()
        Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
            controller.setup().get().setContent {
                ZuhauseTheme {
                    Column {
                        NoteCorners(PAGE, seen)
                        SettingsGroup(rows = listOf { NoteCorners(GROUP_ON_PAGE, seen) })
                        Box(Modifier.weight(1f)) {
                            SheetFrame(title = SHEET, glyph = Glyph.Home) {
                                NoteCorners(SHEET, seen)
                                SettingsGroup(rows = listOf { NoteCorners(GROUP_IN_SHEET, seen) })
                            }
                        }
                    }
                }
            }
            compose.waitForIdle()
        }
        val default = Corners.Default
        assertEquals("on the page", default.card to default.control, seen[PAGE])
        assertEquals("in a group on the page", 12.dp to 12.dp, seen[GROUP_ON_PAGE])
        assertEquals("in a sheet", default.block to default.block, seen[SHEET])
        assertEquals("in a group in a sheet", 8.dp to 8.dp, seen[GROUP_IN_SHEET])
        assertEquals("a block in a sheet", 16.dp, default.block)
    }

    // Notes the corner of a surface and of a control where it is laid, under [name].
    @Composable
    private fun NoteCorners(name: String, seen: MutableMap<String, Pair<Dp, Dp>>) {
        val surface = Radii.card
        val control = Radii.control
        SideEffect { seen[name] = surface to control }
    }

    private companion object {
        const val PAGE = "page"
        const val GROUP_ON_PAGE = "group on the page"
        const val SHEET = "sheet"
        const val GROUP_IN_SHEET = "group in a sheet"
    }
}
