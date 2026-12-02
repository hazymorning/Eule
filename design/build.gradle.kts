plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.detekt)
}

android {
    namespace = "io.github.hazymorning.zuhause.design"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        minSdk = libs.versions.minSdk.get().toInt()
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        warningsAsErrors = true
        checkAllWarnings = true
        // These compare the pinned versions with releases since, so a build would fail later for nothing it changed.
        // Updating a dependency is a deliberate step of its own.
        disable += listOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
        // Each string key names its slot, so one word in two slots is two keys (glossary, section 3).
        disable += "DuplicateStrings"
    }
}

kotlin {
    explicitApi()
    compilerOptions {
        allWarningsAsErrors = true
    }
}

detekt {
    buildUponDefaultConfig = true
    allRules = true
}

// detekt adds only its analysis without type resolution to check. The debug variant covers
// every source set; the release variants hold the same sources.
tasks.check {
    dependsOn("detektDebug", "detektDebugUnitTest")
}

dependencies {
    api(platform(libs.compose.bom))
    api(libs.compose.runtime)
    api(libs.compose.ui.graphics)
    api(libs.compose.ui.text)
    api(libs.compose.foundation)
    // Material 3 runs underneath the theme only; feature code never sees it.
    implementation(libs.compose.material3)
    // A back gesture cancels a move in edit mode (Move.kt).
    implementation(libs.activity.compose)
    testImplementation(libs.junit)
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
