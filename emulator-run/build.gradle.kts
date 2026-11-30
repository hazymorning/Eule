plugins {
    alias(libs.plugins.android.test)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.detekt)
}

// Scenarios and the startup profile generator for the release app. They run on an emulator:
// the scenarios against the release APK, the generator against the plugin's non-minified copy.
android {
    namespace = "io.github.hazymorning.zuhause.emulatorrun"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    targetProjectPath = ":app"
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

baselineProfile {
    // The emulator is the only phone the scenarios run on.
    skipBenchmarksOnEmulator = false
}

detekt {
    buildUponDefaultConfig = true
    allRules = true
}

// AGP gives a test module no lint task, and its check compiles nothing. Building the test APK
// runs the compiler with warnings as errors; detekt adds its analysis with type resolution.
// Both variants hold the same sources.
tasks.check {
    dependsOn("assembleBenchmarkRelease", "detektBenchmarkRelease")
}

dependencies {
    implementation(libs.androidx.test.runner)
    implementation(libs.junit)
    implementation(libs.uiautomator)
    implementation(libs.benchmark.macro.junit4)
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
