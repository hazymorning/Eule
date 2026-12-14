import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.hazymorning.malu"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        // Differs from the namespace on purpose, so that the app installs as an update over existing installs.
        applicationId = "io.github.hazymorning.zuhause"
        minSdk = 29
        targetSdk = 36
        versionCode = 112
        versionName = "0.1.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Lists the app's languages for the per-app language setting of Android 13 and newer.
    androidResources {
        generateLocaleConfig = true
    }

    // Before Android 13 the app switches its language itself, so every language must ship in the base APK.
    bundle {
        language {
            enableSplit = false
        }
    }

    lint {
        abortOnError = true
        warningsAsErrors = true
        error += setOf("MissingTranslation", "ExtraTranslation", "HardcodedText", "SetTextI18n", "ComposeHardcodedText")
        // Version reminders need the network and say nothing about the code.
        disable += setOf("GradleDependency", "NewerVersionAvailable", "AndroidGradlePluginVersion", "OldTargetApi")
    }

    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}", "/META-INF/versions/9/OSGI-INF/MANIFEST.MF")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

tasks.register<Exec>("jsTest") {
    description = "Runs the dashboard format tests in Node."
    group = "verification"
    workingDir = file("src/test/js")
    commandLine("sh", "-c", "npm ci --ignore-scripts --no-audit --no-fund --silent && node --test")
}

// The connection tests talk to the Home Assistant that start.sh pins: another pin, or another server, runs them again
// instead of taking their results from the build cache.
tasks.withType<Test>().configureEach {
    inputs.file(rootProject.file("testing/home-assistant/start.sh"))
        .withPropertyName("homeAssistant")
        .withPathSensitivity(PathSensitivity.NONE)
    inputs.property("homeAssistantUrl", providers.environmentVariable("HA_URL").orElse(""))
}

// Every gap and size is a role from :design; the app's own checks include that one.
tasks.named("check") { dependsOn(":designCheck") }

dependencies {
    implementation(project(":design"))
    implementation(libs.androidx.core)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.process)
    implementation(libs.androidx.webkit)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.okhttp)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.kotlinx.coroutines.android)

    lintChecks(project(":lint-rules"))

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}
