package io.github.hazymorning.zuhause.emulatorrun

import androidx.benchmark.macro.junit4.BaselineProfileRule
import org.junit.Rule
import org.junit.Test

class StartupProfileGenerator {
    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun startup() {
        rule.collect(packageName = APP_PACKAGE, includeInStartupProfile = true) {
            pressHome()
            startActivityAndWait()
        }
    }
}
