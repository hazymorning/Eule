import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// The version has a file of its own because a change to it is what releases a build.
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
    // The tests show the real pages on the homes recorded for :layout's tests.
    sourceSets.getByName("test").resources.directories += rootProject.file("layout/src/test/resources").path
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            // The render harness is a tool, not a test: only its own task runs it.
            all { it.exclude("io/github/hazymorning/zuhause/render/**") }
        }
    }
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
    val keys =
        listOf(
            "specimen",
            "state",
            "instance",
            "theme",
            "fontScale",
            "phone",
            "photos",
            "covers",
            "fixtures",
            "locale",
            "accent",
        )
    keys.forEach { key ->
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
    implementation(project(":design"))
    implementation(project(":ha-client"))
    implementation(project(":layout"))
    // The contract with the app's building blocks, and the blocks it holds.
    implementation(project(":feature:api"))
    implementation(project(":feature:now"))
    implementation(project(":feature:bundles"))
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
    // A back without an edge, a page's pull down, tells NavDisplay's transition apart from the back gesture.
    implementation(libs.navigationevent.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.profileinstaller)
    testImplementation(libs.junit)
    // The sign-in stand-in that reads the live home for each render.
    testDebugImplementation(testFixtures(project(":ha-client")))
    // What is going on now as its list and pages show it, for the renders and the measured gaps.
    testDebugImplementation(testFixtures(project(":feature:now")))
    testDebugImplementation(libs.robolectric)
    testDebugImplementation(platform(libs.compose.bom))
    testDebugImplementation(libs.compose.ui.test.junit4)
}
