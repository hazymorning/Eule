package io.github.hazymorning.zuhause.emulatorrun

import androidx.benchmark.macro.FrameTimingMetric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import org.junit.Rule
import org.junit.Test

class ColdStartScenario {
    @get:Rule
    val scenario = ScenarioRule()

    @Test
    fun tidy() {
        scenario.run(Instance.Tidy, listOf(StartupTimingMetric(), FrameTimingMetric()), StartupMode.COLD) {
            pressHome()
            startActivityAndWait()
        }
    }
}
