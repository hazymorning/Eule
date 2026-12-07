plugins {
    alias(libs.plugins.android.library)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// What is going on now in the home, at the end of Home's head: the weather now and ahead, and what asks for a look,
// such as an open window before the rain, an alarm or an update; and who sees what of it.
android {
    namespace = "io.github.hazymorning.zuhause.feature.now"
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
    // The tests read the homes recorded for :layout's tests, and the words in the app's languages.
    sourceSets.getByName("test").resources.directories += rootProject.file("layout/src/test/resources").path
    // The list and the pages as the app's renders and its measured gaps show them, each on a state of their own.
    testFixtures {
        enable = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

kotlin {
    explicitApi()
}

dependencies {
    implementation(project(":feature:api"))
    // What the home keeps for everyone and for each user comes as JSON.
    implementation(libs.kotlinx.serialization.json)
    testFixturesImplementation(project(":feature:api"))
    testImplementation(libs.junit)
    testImplementation(testFixtures(project(":ha-client")))
    testImplementation(libs.robolectric)
}
