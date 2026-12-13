package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.Library
import io.github.hazymorning.balm.ha.EntitySnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewPageTest {
    private val script = Block(kind = BlockKind.SCRIPT, name = "Lights", content = "ha.call('light.turn_on', {})", enabled = false)
    private val library = Library(listOf(script))

    @Test
    fun aDraftsPreviewIsMarked() {
        assertTrue(PageBuilder.preview(library, script, EntitySnapshot(), "en").preview)
    }

    @Test
    fun theDashboardIsNot() {
        assertFalse(PageBuilder.dashboard(library, EntitySnapshot(), Insets(), "en").preview)
    }
}
