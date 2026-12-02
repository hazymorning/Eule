import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.baselineprofile)
    alias(libs.plugins.detekt)
}

// The version has a file of its own because a change to it starts the emulator run and the release.
val appVersion = Properties().apply {
    load(providers.fileContents(layout.projectDirectory.file("version.properties")).asText.get().reader())
}

// A manifest value, not code: an APK built for another address has the same dex.
val updateAddress = providers.gradleProperty("zuhause.updateAddress")
    .orElse("https://github.com/hazymorning/Eule/releases/latest/download/update.json")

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
        manifestPlaceholders["updateAddress"] = updateAddress.get()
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
        // These compare the pinned versions with releases since, so a build would fail later for nothing it changed.
        // Updating a dependency is a deliberate step of its own.
        disable += listOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
        checkDependencies = true
        // It counts synthetic accessors against the 64K method limit, which the app is far from; with the
        // dependencies checked it also flags every private top-level function :ha-client and :layout call
        // from a lambda.
        disable += "SyntheticAccessor"
        // Each string key names its slot, so one word in two slots is two keys (glossary, section 3).
        disable += "DuplicateStrings"
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // The render harness and the live check are tools, not tests: only their own tasks run
            // them. Without them, :app has no unit tests.
            all {
                it.exclude("io/github/hazymorning/zuhause/render/**", "io/github/hazymorning/zuhause/live/**")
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

tasks.register<Test>("render") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Renders specimens to PNG files, fed by a live tidy or grown instance."
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    useJUnit()
    include("io/github/hazymorning/zuhause/render/**")
    val directory = providers.gradleProperty("render.dir").getOrElse("/tmp/renders")
    systemProperty("render.dir", directory)
    listOf("specimen", "state", "instance", "theme", "fontScale", "phone", "photos", "fixtures", "locale").forEach { key ->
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

tasks.register<Test>("liveCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Runs the app core against the tidy and grown instances and prints what it measured."
    val unitTest = tasks.named<Test>("testDebugUnitTest").get()
    testClassesDirs = unitTest.testClassesDirs
    classpath = unitTest.classpath
    useJUnit()
    include("io/github/hazymorning/zuhause/live/**")
    doNotTrackState("Each run reads the live instances.")
    testLogging {
        events("passed", "failed")
        showStandardStreams = true
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
    }
}

dependencies {
    implementation(project(":design"))
    implementation(project(":ha-client"))
    implementation(project(":layout"))
    implementation(libs.kotlinx.coroutines.android)
    // The stored files are JSON.
    implementation(libs.kotlinx.serialization.json)
    // Marks discovery's code paths for the connectivity extension levels they need (RequiresExtension).
    implementation(libs.annotation)
    // The update's check and download; the same client :ha-client ships, so the APK does not grow.
    implementation(libs.okhttp)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.foundation)
    implementation(libs.activity.compose)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    // The room's own back handler, which drives the room transition from the back gesture.
    implementation(libs.navigationevent.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.profileinstaller)
    baselineProfile(project(":emulator-run"))
    // The sign-in stand-in that reads the live home for each render.
    testDebugImplementation(testFixtures(project(":ha-client")))
    testDebugImplementation(libs.junit)
    testDebugImplementation(libs.robolectric)
    testDebugImplementation(platform(libs.compose.bom))
    testDebugImplementation(libs.compose.ui.test.junit4)
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
