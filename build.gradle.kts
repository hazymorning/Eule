plugins {
    base
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

// Colours, type and measures are what makes screens drift apart, so they live in :design alone: the app's code takes
// colours and type from the theme (Zuhause.colours, Zuhause.type), never writes its own, and no code but the theme's
// writes a number of dp or sp: every distance is a role of Spacing, every size one of Sizes or Radii. A heading's gap
// belongs to the column that holds the heading (Arrangement.spacedBy), never to a padding, so that it goes where the
// heading goes. No surface has an outline, in :design or the app: cards and controls stand apart by their tone, and
// in the light theme by their shadow, never by a fine line around them.
val designCheck = tasks.register("designCheck") {
    group = LifecycleBasePlugin.VERIFICATION_GROUP
    description = "Rejects colours, text styles and measures written outside :design's theme, and outlines anywhere."
    // The app and its building blocks, which write no colour, type or measure of their own either.
    val sources = fileTree("app/src/main") { include("**/*.kt", "res/**/*.xml") } +
        fileTree("feature") { include("*/src/main/**/*.kt", "*/src/main/res/**/*.xml") }
    val kit = fileTree("design/src/main") { include("**/*.kt") }
    val theme = fileTree("design/src/main/kotlin/io/github/hazymorning/zuhause/design/theme") { include("**/*.kt") }
    inputs.files(sources, kit)
    val root = rootDir
    val designPath = "io/github/hazymorning/zuhause/design"
    doLast {
        val kotlin = Regex("""\bColor\s*\(|\bColor\.(?!Unspecified\b|Transparent\b)\w|\b0x[0-9A-Fa-f]{8}\b|""" +
            """\bTextStyle\s*\(|\bFontWeight\b|\bfontSize\s*=|\.sp\b""")
        val xml = Regex("""(?<!&)#[0-9A-Fa-f]{6,8}\b|@color/|\btextSize\b|\bfontFamily\b""")
        val outline = Regex("""\.border\s*\(|\bBorderStroke\b""")
        // A shape rounded otherwise than by Radii's rule, which nests every corner in the one around it and keeps it at
        // most a third of its face's side: a pill, a disc, or a corner of its own. Only Radii itself makes the shape,
        // and the remote's D-pad alone is round, as it is by its nature.
        val roundness = Regex("""\bRoundedCornerShape\s*\(|\bCircleShape\b|\bCutCornerShape\b""")
        val shapers = setOf("theme/Radii.kt", "remote/DpadCard.kt").map { "design/src/main/kotlin/$designPath/$it" }
        // A number of dp or sp, but nothing: 0.dp is where no measure is.
        val measure = Regex("""(?<![\w.])(?!0\.dp\b)\d+(\.\d+)?f?\.(dp|sp)\b|\bDp\s*\(""")
        val headingGap = Regex("""padding\([^)]*Spacing\.heading\b""")
        fun findings(files: Iterable<File>, rule: (File) -> Regex) =
            files.sorted().flatMap { file ->
                file.readLines().mapIndexedNotNull { index, line ->
                    val code = line.substringBefore("//")
                    "${file.relativeTo(root)}:${index + 1}: ${line.trim()}".takeIf { rule(file).containsMatchIn(code) }
                }
            }
        val styles = findings(sources.files) { if (it.extension == "kt") kotlin else xml }
        val code = sources.files.filter { it.extension == "kt" } + kit.files
        val outlines = findings(code) { outline }
        val measures = findings(code - theme.files) { measure }
        val headingGaps = findings(code) { headingGap }
        val shapes = findings(code.filterNot { it.relativeTo(root).invariantSeparatorsPath in shapers }) { roundness }
        val problems =
            listOfNotNull(
                styles.takeIf { it.isNotEmpty() }?.let { "Take colours and text styles from :design." to it },
                outlines.takeIf { it.isNotEmpty() }?.let { "Draw no outlines: a face stands out by its tone." to it },
                measures.takeIf { it.isNotEmpty() }?.let {
                    "Take distances from Spacing and sizes from Sizes or Radii: only the theme writes dp." to it
                },
                headingGaps.takeIf { it.isNotEmpty() }?.let {
                    "Leave a heading's gap to the column that holds it: Arrangement.spacedBy(Spacing.heading)." to it
                },
                shapes.takeIf { it.isNotEmpty() }?.let {
                    "Round a face by rounded(Radii.…) alone: no corner of its own, no pill, no disc." to it
                },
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
