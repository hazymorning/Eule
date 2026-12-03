plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Colours and type are what makes screens drift apart, so they live in :design alone: the app's code takes them from
// the theme (Zuhause.colours, Zuhause.type), never writes its own. Spacing and sizes are not checked; the screens
// use the Spacing scale by convention.
val designCheck = tasks.register("designCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Rejects colours and text styles written outside :design."
    val sources = fileTree("app/src/main") { include("**/*.kt", "res/**/*.xml") }
    inputs.files(sources)
    val root = rootDir
    doLast {
        val kotlin = Regex("""\bColor\s*\(|\bColor\.(?!Unspecified\b|Transparent\b)\w|\b0x[0-9A-Fa-f]{8}\b|""" +
            """\bTextStyle\s*\(|\bFontWeight\b|\bfontSize\s*=|\.sp\b""")
        val xml = Regex("""(?<!&)#[0-9A-Fa-f]{6,8}\b|@color/|\btextSize\b|\bfontFamily\b""")
        val findings = sources.files.sorted().flatMap { file ->
            val rule = if (file.extension == "kt") kotlin else xml
            file.readLines().mapIndexedNotNull { index, line ->
                val code = line.substringBefore("//")
                "${file.relativeTo(root)}:${index + 1}: ${line.trim()}".takeIf { rule.containsMatchIn(code) }
            }
        }
        if (findings.isNotEmpty()) {
            throw GradleException("Take colours and text styles from :design.\n" + findings.joinToString("\n"))
        }
    }
}

tasks.check {
    dependsOn(designCheck)
}
