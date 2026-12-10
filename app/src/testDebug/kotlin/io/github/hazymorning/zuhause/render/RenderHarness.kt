package io.github.hazymorning.zuhause.render

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteractionsProvider
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.time.Duration.Companion.seconds

/**
 * Renders specimens to PNG files with Robolectric's native graphics, each fed by a home fetched
 * live from an instance. It makes images to look at; run it with `./gradlew :app:render`, which
 * passes the requested renders (see [Render.requested]). It asserts two things only: that a tall
 * specimen is not cut off, and that a sheet's margins are one on all four sides (in the dark
 * theme, where nothing casts a shadow past its edge), the one under it once what it holds has
 * scrolled to its end.
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class RenderHarness(private val render: Render) {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun render() {
        val home = render.instance?.let { runBlocking { withTimeout(fetchTimeout) { it.home() } } }
        RuntimeEnvironment.setQualifiers(render.qualifiers)
        RuntimeEnvironment.setFontScale(render.fontScale)
        var density = 1f
        // A sheet's margins are measured in the dark theme, where nothing casts a shadow past its edge.
        val isSheet = render.state in render.specimen.sheets && render.theme == Render.Theme.Dark
        var end: Bitmap? = null
        val image =
            Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
                val activity = controller.setup().get()
                density = activity.resources.displayMetrics.density
                activity.enableEdgeToEdge()
                activity.setContent {
                    ZuhauseTheme(accent = Render.accent) { Box(Modifier.testTag(SPECIMEN)) { render.content(home) } }
                }
                render.specimen.taps[render.state]?.forEach { tag -> compose.tap(tag) }
                render.specimen.scrolls[render.state]?.let { dp -> compose.scrollList(by = dp * density) }
                render.specimen.pulls[render.state]?.let { dp -> compose.pullList(by = dp * density) }
                val node = if (render.specimen.tall) compose.onNodeWithTag(SPECIMEN) else compose.onRoot()
                val shown = node.fetchSemanticsNode()
                check(shown.size.height < activity.resources.displayMetrics.heightPixels || !render.specimen.tall) {
                    "$render is as tall as the window and cut off: shorten it or split it into states"
                }
                node.captureToImage().asAndroidBitmap().also {
                    if (isSheet) {
                        compose.scrollToEnd()
                        end = node.captureToImage().asAndroidBitmap()
                    }
                }
            }
        val directory = File(checkNotNull(System.getProperty("render.dir")) { "Run ./gradlew :app:render" })
        directory.mkdirs()
        File(directory, "$render.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, LOSSLESS, it) }
        if (isSheet) {
            val rhythm = image.sheetRhythm(density)
            val margins = image.sheetMargins(density, end = checkNotNull(end))
            check(margins.isEven(render.fontScale)) {
                "$render: the sheet's margins are not one: $margins"
            }
            // A sheet whose content does not scroll keeps one height and one gap from its head to its foot.
            val isRead = render.fontScale == 1f && image.sameAs(end) && render.state !in render.specimen.pictures
            if (isRead) check(rhythm.isEven(density)) { "$render: the sheet keeps no one height and gap: $rhythm" }
        }
    }

    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun renders(): List<Array<Any>> = Render.requested().map { arrayOf(it) }
    }
}

// Scrolls what scrolls up and down in the render, the first such, to its end, where there is any.
private fun SemanticsNodeInteractionsProvider.scrollToEnd() {
    val vertical = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    val scrolls = onAllNodes(vertical and hasScrollAction())
    val range = scrolls.fetchSemanticsNodes().firstOrNull()?.config?.get(SemanticsProperties.VerticalScrollAxisRange)
    val rest = range?.run { maxValue() - value() } ?: 0f
    if (rest > 0) scrolls.onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { scroll -> scroll(0f, rest) }
}

// Taps what the node tagged [tag] is, or holds, to be tapped: by its action rather than a touch, which misses what lies
// scrolled out of the window.
private fun SemanticsNodeInteractionsProvider.tap(tag: String) {
    val tagged = hasTestTag(tag)
    onNode(hasClickAction() and (tagged or hasAnyAncestor(tagged))).performSemanticsAction(SemanticsActions.OnClick)
}

// Scrolls the screen's list, the first that scrolls up and down, [by] pixels down.
private fun SemanticsNodeInteractionsProvider.scrollList(by: Float) {
    val vertical = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    onAllNodes(vertical and hasScrollAction()).onFirst().performSemanticsAction(SemanticsActions.ScrollBy) { scroll ->
        scroll(0f, by)
    }
}

// Pulls the screen's list [by] pixels down with a finger that stays down, in steps past the touch slop.
private fun SemanticsNodeInteractionsProvider.pullList(by: Float) {
    val vertical = SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange)
    onAllNodes(vertical and hasScrollAction()).onFirst().performTouchInput {
        down(center)
        repeat(PULL_STEPS) { moveBy(Offset(0f, by / PULL_STEPS)) }
    }
}

private const val PULL_STEPS = 12

private val fetchTimeout = 10.seconds

private const val SPECIMEN = "specimen"

// PNG is lossless; Bitmap.compress ignores the quality for it.
private const val LOSSLESS = 100
