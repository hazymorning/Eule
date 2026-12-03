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
// use the Spacing scale by convention. No surface has an outline, in :design or the app: cards and controls stand
// apart by their tone, and in the light theme by their shadow, never by a fine line around them.
val designCheck = tasks.register("designCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Rejects colours and text styles written outside :design, and outlines anywhere."
    val sources = fileTree("app/src/main") { include("**/*.kt", "res/**/*.xml") }
    val kit = fileTree("design/src/main") { include("**/*.kt") }
    inputs.files(sources, kit)
    val root = rootDir
    doLast {
        val kotlin = Regex("""\bColor\s*\(|\bColor\.(?!Unspecified\b|Transparent\b)\w|\b0x[0-9A-Fa-f]{8}\b|""" +
            """\bTextStyle\s*\(|\bFontWeight\b|\bfontSize\s*=|\.sp\b""")
        val xml = Regex("""(?<!&)#[0-9A-Fa-f]{6,8}\b|@color/|\btextSize\b|\bfontFamily\b""")
        val outline = Regex("""\.border\s*\(|\bBorderStroke\b""")
        fun findings(files: Iterable<File>, rule: (File) -> Regex) =
            files.sorted().flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    val code = line.substringBefore("//")
                    "${file.relativeTo(root)}:${index + 1}: ${line.trim()}".takeIf { rule(file).containsMatchIn(code) }
                }
            }
        val styles = findings(sources.files) { if (it.extension == "kt") kotlin else xml }
        val outlines = findings(sources.files.filter { it.extension == "kt" } + kit.files) { outline }
        val problems =
            listOfNotNull(
                styles.takeIf { it.isNotEmpty() }?.let { "Take colours and text styles from :design." to it },
                outlines.takeIf { it.isNotEmpty() }?.let { "Draw no outlines: a face stands out by its tone." to it },
            )
        if (problems.isNotEmpty()) {
            val report = problems.joinToString("\n") { (title, lines) -> (listOf(title) + lines).joinToString("\n") }
            throw GradleException(report)
        }
    }
}

tasks.check {
    dependsOn(designCheck)
}
