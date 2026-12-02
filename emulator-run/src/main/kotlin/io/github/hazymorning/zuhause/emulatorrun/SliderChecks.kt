package io.github.hazymorning.zuhause.emulatorrun

import android.graphics.Rect
import android.os.SystemClock
import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import java.util.regex.Pattern
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * A light's brightness dragged and tapped on Home, and a speaker's volume held and dragged on the Music tab: each bar
 * must show the new value from the moment the finger lifts, and keep it for longer than the app waits for Home
 * Assistant's report. The values are read as TalkBack reads them.
 */
internal class SliderChecks(private val app: AppDriver) {
    private val device = app.device
    private val automation = InstrumentationRegistry.getInstrumentation().uiAutomation

    /** The ceiling light's bar on Home dragged from far right to a third. */
    fun brightnessDragged() {
        app.homeTop()
        val bar = sliderIn(AppTags.CEILING)
        val before = valueAt(bar)
        val y = bar.centerY()
        val from = bar.left + bar.width() * DRAG_FROM / PERCENT
        device.swipe(from, y, bar.left + bar.width() * DRAG_TO / PERCENT, y, DRAG_STEPS)
        val near = DRAG_TO / PERCENT.toFloat()
        keeps(bar = bar, before = before, near = near, what = "The ceiling light dragged to $DRAG_TO %")
    }

    /** A tap near the right end of the ceiling light's bar on Home. */
    fun brightnessTapped() {
        app.homeTop()
        val bar = sliderIn(AppTags.CEILING)
        val before = valueAt(bar)
        device.click(bar.left + bar.width() * TAP_AT / PERCENT, bar.centerY())
        val near = TAP_AT / PERCENT.toFloat()
        keeps(bar = bar, before = before, near = near, what = "The ceiling light tapped at $TAP_AT %")
    }

    /** The first volume on the Music tab held still, then dragged by a quarter of its bar towards its middle. */
    fun volumeHeldAndDragged() {
        app.await(By.res(AppTags.TAB_MUSIC)).click()
        app.await(By.res(AppTags.TAB_MUSIC).selected(true))
        device.waitForIdle()
        val bar = checkNotNull(volume()) { "The Music tab shows no volume." }
        val before = valueAt(bar)
        val quarter = bar.width() / QUARTER * if (before > HALF) -1 else 1
        val y = bar.centerY()
        // A drag holds the finger still for a long press before it moves.
        device.drag(bar.centerX(), y, bar.centerX() + quarter, y, DRAG_STEPS)
        val near = (before + quarter.toFloat() / bar.width()).coerceIn(minimumValue = 0f, maximumValue = 1f)
        keeps(bar = bar, before = before, near = near, what = "The volume held and dragged by a quarter")
        app.await(By.res(AppTags.TAB_HOME)).click()
    }

    // The bounds of the slider inside the card tagged [card], scrolled into view.
    private fun sliderIn(card: String): Rect {
        val slider = app.scrolledTo(By.res(card)).findObject(By.clazz(SEEK_BAR))
        return checkNotNull(slider) { "The card $card shows no slider." }.visibleBounds
    }

    // The bounds of the first slider on screen whose value is a percentage: a volume on the Music tab.
    private fun volume(): Rect? =
        sliders().firstOrNull { PERCENTAGE.matcher(it.stateDescription ?: "").find() }?.bounds()

    // After a touch on [bar] that moved its value from [before] towards [near]: the bar shows the new value as the
    // finger lifts, and the same value for longer than the app waits for Home Assistant's report.
    private fun keeps(bar: Rect, before: Float, near: Float, what: String) {
        val lifted = valueAt(bar)
        check(abs(lifted - before) >= MOVED && abs(lifted - near) <= NEAR) {
            "$what showed ${percent(lifted)} when the finger lifted, from ${percent(before)}."
        }
        val until = SystemClock.uptimeMillis() + WATCH
        while (SystemClock.uptimeMillis() < until) {
            val now = valueAt(bar)
            check(abs(now - lifted) <= STEADY) {
                "$what moved from ${percent(lifted)} to ${percent(now)} after the finger lifted."
            }
            SystemClock.sleep(SAMPLE)
        }
    }

    // The value the slider over [bar]'s centre reports to TalkBack, from 0 to 1: what its bar shows.
    private fun valueAt(bar: Rect): Float {
        val centre = bar.centerX() to bar.centerY()
        val slider = sliders().lastOrNull { it.bounds().contains(centre.first, centre.second) }
        checkNotNull(slider) { "No slider is at $bar." }.refresh()
        return checkNotNull(slider.rangeInfo) { "The slider at $bar reports no value." }.current
    }

    // The sliders in every window on screen, as UiAutomator searches them: the active one is not always the app's.
    private fun sliders(): List<AccessibilityNodeInfo> {
        val roots = automation.windows.mapNotNull { it.root }.ifEmpty { listOfNotNull(automation.rootInActiveWindow) }
        return roots.flatMap { root -> root.all { it.className == SEEK_BAR } }
    }

    private companion object {
        const val SEEK_BAR = "android.widget.SeekBar"
        val PERCENTAGE: Pattern = Pattern.compile("""\d+[\s\u00A0\u202F]?%""")
        const val PERCENT = 100
        const val DRAG_FROM = 90
        const val DRAG_TO = 30
        const val TAP_AT = 85
        const val DRAG_STEPS = 40
        const val QUARTER = 4
        const val HALF = 0.5f
        const val MOVED = 0.15f
        const val NEAR = 0.08f
        const val STEADY = 0.03f
        const val WATCH = 5_000L
        const val SAMPLE = 150L
    }
}

// This node and every node under it, depth first.
private fun AccessibilityNodeInfo.all(test: (AccessibilityNodeInfo) -> Boolean): List<AccessibilityNodeInfo> =
    listOfNotNull(takeIf(test)) + (0 until childCount).flatMap { getChild(it)?.all(test).orEmpty() }

private fun AccessibilityNodeInfo.bounds(): Rect = Rect().also(::getBoundsInScreen)

private fun percent(value: Float): String = "${(value * WHOLE).roundToInt()} %"

private const val WHOLE = 100
