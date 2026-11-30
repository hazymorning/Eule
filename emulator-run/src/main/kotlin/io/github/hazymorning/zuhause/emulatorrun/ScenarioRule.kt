package io.github.hazymorning.zuhause.emulatorrun

import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.benchmark.macro.Metric
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.TestRule
import org.junit.runner.Description
import org.junit.runners.model.Statement
import java.io.File

internal const val APP_PACKAGE = "io.github.hazymorning.zuhause"

private const val ITERATIONS = 5

/**
 * Runs a scenario's [path][run] through the release app: measured first, then once more while the
 * screen is recorded, ending with a screenshot. The recorded pass is separate because the emulator
 * encodes video on the same CPU that draws the frames being measured.
 */
class ScenarioRule : TestRule {
    private val benchmark = MacrobenchmarkRule()
    private var name: String? = null

    override fun apply(base: Statement, description: Description): Statement {
        val named =
            object : Statement() {
                override fun evaluate() {
                    name = "${description.testClass.simpleName}_${description.methodName}"
                    base.evaluate()
                }
            }
        return benchmark.apply(named, description)
    }

    fun run(
        instance: Instance,
        metrics: List<Metric>,
        startupMode: StartupMode?,
        setup: MacrobenchmarkScope.() -> Unit = {},
        path: MacrobenchmarkScope.() -> Unit,
    ) {
        instance.requireReachable()
        benchmark.measureRepeated(
            packageName = APP_PACKAGE,
            metrics = metrics,
            iterations = ITERATIONS,
            startupMode = startupMode,
            setupBlock = setup,
            measureBlock = path,
        )
        val name = checkNotNull(name) { "ScenarioRule runs only as a JUnit rule." }
        val scope = MacrobenchmarkScope(APP_PACKAGE, launchWithClearTask = true)
        scope.killProcess()
        scope.setup()
        val output = outputDirectory()
        recordScreen(File(output, "$name.mp4")) { scope.path() }
        val screenshot = File(output, "$name.png")
        check(scope.device.takeScreenshot(screenshot)) { "No screenshot at $screenshot." }
    }

    // The emulator run and Gradle both pass this directory; macrobenchmark writes its results there.
    private fun outputDirectory(): File {
        val path = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
        return File(requireNotNull(path) { "The instrumentation argument additionalTestOutputDir is missing." })
    }
}
