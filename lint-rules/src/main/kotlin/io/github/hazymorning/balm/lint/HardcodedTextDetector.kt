package io.github.hazymorning.balm.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.ConstantEvaluator
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiMethod
import org.jetbrains.uast.UBinaryExpression
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UExpression
import org.jetbrains.uast.ULiteralExpression
import org.jetbrains.uast.UPolyadicExpression
import org.jetbrains.uast.UReferenceExpression
import org.jetbrains.uast.UastBinaryOperator

/**
 * Android lint finds hardcoded text only in layout XML. This finds it where this app shows text: string literals
 * handed to Compose and Android UI calls under a text parameter, and assigned to semantics descriptions.
 */
class HardcodedTextDetector : Detector(), SourceCodeScanner {

    override fun getApplicableUastTypes(): List<Class<out UElement>> =
        listOf(UCallExpression::class.java, UBinaryExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitCallExpression(node: UCallExpression) {
            val method = node.resolve() ?: return
            if (!isUserInterface(context, method)) return
            for ((argument, parameter) in context.evaluator.computeArgumentMapping(node, method)) {
                if (parameter.name in TEXT_PARAMETERS) check(context, argument)
            }
        }

        override fun visitBinaryExpression(node: UBinaryExpression) {
            if (node.operator != UastBinaryOperator.ASSIGN) return
            val target = (node.leftOperand as? UReferenceExpression)?.resolvedName ?: return
            if (target in SEMANTIC_PROPERTIES) check(context, node.rightOperand)
        }
    }

    private fun isUserInterface(context: JavaContext, method: PsiMethod): Boolean {
        if (method.hasAnnotation("androidx.compose.runtime.Composable")) return true
        val owner = method.containingClass?.qualifiedName ?: return false
        return UI_PACKAGES.any { owner.startsWith(it) }
    }

    private fun check(context: JavaContext, argument: UExpression) {
        val text = literalText(argument) ?: return
        if (text.none { it.isLetter() }) return
        context.report(
            ISSUE,
            argument,
            context.getLocation(argument),
            "User-facing text \"${text.take(40)}\" is hardcoded; move it to a string resource.",
        )
    }

    /**
     * The literal characters of a string expression, interpolated parts left out. Parts are searched in depth: Kotlin
     * wraps a literal in a template, and a label may travel as the first half of a "text to action" pair.
     */
    private fun literalText(expression: UExpression): String? = when (expression) {
        is ULiteralExpression -> expression.value as? String
        is UPolyadicExpression -> expression.operands.mapNotNull(::literalText).joinToString("")
        else -> ConstantEvaluator.evaluateString(null, expression, false)
    }

    companion object {
        // Also the app's own: subtitles, error texts, confirm labels and the label of a "text to action" pair.
        private val TEXT_PARAMETERS = setOf(
            "text", "contentDescription", "label", "title", "message", "placeholder", "actionLabel",
            "stateDescription", "onClickLabel", "onLongClickLabel", "supportingText", "hint",
            "subtitle", "error", "confirm", "action", "secondary",
        )
        private val SEMANTIC_PROPERTIES = setOf("contentDescription", "stateDescription", "paneTitle")
        private val UI_PACKAGES = listOf("androidx.compose.", "android.widget.", "android.app.")

        val ISSUE: Issue = Issue.create(
            id = "ComposeHardcodedText",
            briefDescription = "Hardcoded user-facing text",
            explanation = "Text that people read belongs in string resources, so that every language gets it.",
            category = Category.I18N,
            priority = 6,
            severity = Severity.ERROR,
            implementation = Implementation(HardcodedTextDetector::class.java, Scope.JAVA_FILE_SCOPE),
        )
    }
}
