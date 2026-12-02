import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.android.lint)
    alias(libs.plugins.detekt)
}

java {
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

kotlin {
    explicitApi()
    compilerOptions {
        jvmTarget = JvmTarget.JVM_1_8
        // Android 29 offers the Java 8 library; newer JDK APIs would fail at run time there.
        freeCompilerArgs.add("-Xjdk-release=1.8")
        allWarningsAsErrors = true
    }
}

lint {
    warningsAsErrors = true
    checkAllWarnings = true
    // These compare the pinned versions with releases since, so a build would fail later for nothing it changed.
    // Updating a dependency is a deliberate step of its own.
    disable += listOf("NewerVersionAvailable", "GradleDependency", "AndroidGradlePluginVersion")
}

detekt {
    buildUponDefaultConfig = true
    allRules = true
}

// detekt adds only its analysis without type resolution to check.
tasks.check {
    dependsOn(tasks.detektMain, tasks.detektTest)
}

// The tests read the room words and left-out words from the app's string resources, the one place they are written.
tasks.test {
    inputs.files(rootProject.fileTree("app/src/main/res") { include("values*/room_words.xml") })
    systemProperty("resources", rootProject.file("app/src/main/res").path)
}

dependencies {
    api(project(":ha-client"))
    // The changes are stored as JSON, and one unreadable change must not cost the others.
    implementation(libs.kotlinx.serialization.json)
    testImplementation(libs.junit)
    // The recorded homes, and what a test changes in them, said in the app's terms.
    testImplementation(testFixtures(project(":ha-client")))
    detektPlugins(libs.detekt.rules.ktlint.wrapper)
}
