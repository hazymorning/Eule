plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.kotlin.jvm) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
}

/** Rejects a loose number for a size outside `:design`: every gap and size is a role from it. */
abstract class DesignCheck : DefaultTask() {
    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val sources: ConfigurableFileCollection

    @get:Internal
    abstract val root: DirectoryProperty

    @TaskAction
    fun check() {
        val tokens = "(Spacing|Sizes|Radius|Elevation|TypeTokens)"
        val rules = listOf(
            // A number turned into a size, also a computed one: what it means belongs in :design.
            Regex("""\.(dp|sp|em)\b"""),
            Regex("""\b(Dp|TextUnit)\s*\("""),
            // A sum of roles is a role that has no name yet.
            Regex("""\b$tokens\.\w+\s*[-+*/]\s*[\w(.]"""),
            Regex("""[\w)]\s*[-+*/]\s*$tokens\."""),
        )
        val base = root.get().asFile
        val problems = buildString {
            sources.files.sorted().forEach { file ->
                val hits = file.readLines().mapIndexedNotNull { index, line ->
                    val code = line.substringBefore("//").trim()
                    if (code.startsWith("import ") || code.startsWith("*") || code.startsWith("/*")) return@mapIndexedNotNull null
                    if (rules.none { it.containsMatchIn(code) }) null else "  ${index + 1}: ${line.trim()}"
                }
                if (hits.isEmpty()) return@forEach
                appendLine("${file.relativeTo(base).invariantSeparatorsPath} uses a number where a role from :design belongs:")
                hits.forEach(::appendLine)
            }
        }
        if (problems.isNotEmpty()) throw GradleException(problems)
    }
}

tasks.register<DesignCheck>("designCheck") {
    group = "verification"
    description = "Rejects loose dp, sp and em values, and sums of roles, outside :design."
    sources.from(fileTree("app/src/main/kotlin") { include("**/*.kt") })
    root.set(layout.projectDirectory)
}
