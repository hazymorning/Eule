import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.detekt)
}

// The version has a file of its own because a change to it starts the emulator run and the release.
val appVersion = Properties().apply {
    load(providers.fileContents(layout.projectDirectory.file("version.properties")).asText.get().reader())
}

android {
    namespace = "io.github.hazymorning.zuhause"
    compileSdk {
        version = release(libs.versions.compileSdk.get().toInt()) {
            minorApiLevel = libs.versions.compileSdkMinor.get().toInt()
        }
    }
    defaultConfig {
        applicationId = "io.github.hazymorning.zuhause"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = appVersion.getProperty("versionCode").toInt()
        versionName = appVersion.getProperty("versionName")
    }
    androidResources {
        generateLocaleConfig = true
        localeFilters += listOf("en", "de")
    }
    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    lint {
        warningsAsErrors = true
        checkAllWarnings = true
        checkDependencies = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // The render harness is a tool, not a test: only the render task runs it. Without it,
            // :app has no unit tests.
            all {
                it.exclude("io/github/hazymorning/zuhause/render/**")
                it.failOnNoDiscoveredTests = false
            }
        }
    }
}

kotlin {
    compilerOptions {
        allWarningsAsErrors = true
    }
}

baselineProfile {
    dexLayoutOptimization = true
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

// Renders screens of the app to PNG files, each fed by a live tidy or grown instance. The
// render.* properties choose the renders; RenderHarness describes them.
tasks.register<Test>("render") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Renders screens to PNG files, fed by a live tidy or grown instance."
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    useJUnit()
    val directory = providers.gradleProperty("render.dir").getOrElse("/tmp/zuhause/renders")
    systemProperty("render.dir", directory)
    listOf("screen", "state", "instance", "theme", "fontScale", "phone").forEach { key ->
        providers.gradleProperty("render.$key").orNull?.let { systemProperty("render.$key", it) }
    }
    systemProperty("robolectric.pixelCopyRenderMode", "hardware")
    doNotTrackState("Each render reads the live instance.")
    testLogging {
        events("passed", "failed")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
    doLast { logger.lifecycle("Renders in $directory") }
}

dependencies {
    implementation(project(":ha-client"))
    implementation(project(":layout"))
    implementation(project(":design"))
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.profileinstaller)
    baselineProfile(project(":emulator-run"))
    testDebugImplementation(libs.junit)
    testDebugImplementation(libs.robolectric)
    testDebugImplementation(platform(libs.compose.bom))
    testDebugImplementation(libs.compose.ui.test.junit4)
    testDebugImplementation(libs.kotlinx.coroutines.core)
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
