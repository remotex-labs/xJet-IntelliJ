package io.remotex.xjet.run

import com.intellij.execution.actions.ConfigurationContext
import com.intellij.execution.actions.LazyRunConfigurationProducer
import com.intellij.execution.configurations.ConfigurationFactory
import com.intellij.openapi.util.Ref
import com.intellij.openapi.util.io.FileUtil
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiFile
import com.intellij.psi.util.PsiTreeUtil
import io.remotex.xjet.gutter.XJetTestElementUtil

/**
 * Creates xJet run configurations from a right-click in a test file.
 *
 *  - Inside a `test()` / `it()` / `describe()` call → scope=TEST with full ancestry.
 *  - Anywhere else inside a `*.test.ts` / `*.spec.ts` file → scope=FILE.
 *  - Outside test files → no configuration.
 */
class XJetRunConfigurationProducer : LazyRunConfigurationProducer<XJetRunConfiguration>() {

    override fun getConfigurationFactory(): ConfigurationFactory =
        XJetConfigurationType().configurationFactories.first()

    override fun isConfigurationFromContext(
        configuration: XJetRunConfiguration,
        context: ConfigurationContext
    ): Boolean {
        val candidate = buildSettings(context) ?: return false
        val s = configuration.settings
        if (s.scope != candidate.scope) return false
        if (s.testFilePath != candidate.testFilePath) return false
        if (s.scope == XJetScope.TEST && s.testNamePath != candidate.testNamePath) return false
        return true
    }

    override fun setupConfigurationFromContext(
        configuration: XJetRunConfiguration,
        context: ConfigurationContext,
        sourceElement: Ref<PsiElement>
    ): Boolean {
        val candidate = buildSettings(context) ?: return false
        configuration.settings.copyFrom(candidate)
        configuration.name = when (configuration.settings.scope) {
            XJetScope.SUITE, XJetScope.TEST ->
                configuration.settings.testNameSegments().lastOrNull() ?: "xJet test"
            XJetScope.FILE -> "xJet: " + (configuration.settings.testFilePath.substringAfterLast('/'))
            XJetScope.DIRECTORY -> "xJet: " + (configuration.settings.testDirPath.substringAfterLast('/'))
            XJetScope.ALL -> "xJet"
        }
        // Default workingDir to project base
        if (configuration.settings.workingDir.isBlank()) {
            configuration.settings.workingDir = context.project.basePath.orEmpty()
        }
        return true
    }

    private fun buildSettings(context: ConfigurationContext): XJetRunSettings? {
        val element = context.psiLocation ?: return null
        val file: PsiFile = element.containingFile ?: return null
        val vfile = file.virtualFile ?: return null
        if (!isXJetTestFile(vfile.name)) return null
        val absPath = FileUtil.toSystemIndependentName(vfile.path)

        val settings = XJetRunSettings()
        settings.testFilePath = absPath

        // Look for the most specific test/describe call enclosing the caret.
        val call = findEnclosingTestCall(element)
        if (call != null) {
            val ancestry = XJetTestElementUtil.ancestryFor(call.call, call.name, call.kind)
            settings.scope = when (call.kind) {
                XJetTestElementUtil.Kind.TEST -> XJetScope.TEST
                XJetTestElementUtil.Kind.DESCRIBE -> XJetScope.SUITE
            }
            settings.setTestNameSegments(ancestry)
        } else {
            settings.scope = XJetScope.FILE
        }
        return settings
    }

    private fun findEnclosingTestCall(element: PsiElement): XJetTestElementUtil.CallInfo? {
        var node: PsiElement? = element
        while (node != null) {
            val info = XJetTestElementUtil.match(node)
            if (info != null) return info
            node = node.parent
        }
        // Also try walking up via PsiTreeUtil to JSCallExpression and inspect
        val outer = PsiTreeUtil.getParentOfType(element, com.intellij.lang.javascript.psi.JSCallExpression::class.java, false)
        if (outer != null) {
            val methodExpr = outer.methodExpression as? com.intellij.lang.javascript.psi.JSReferenceExpression
            if (methodExpr != null) {
                // Best-effort: try the leaf identifier of the callee
                val leaf = leftmostIdentifier(methodExpr)
                if (leaf != null) return XJetTestElementUtil.match(leaf)
            }
        }
        return null
    }

    private fun leftmostIdentifier(ref: com.intellij.lang.javascript.psi.JSReferenceExpression): PsiElement? {
        var node: com.intellij.lang.javascript.psi.JSReferenceExpression = ref
        while (true) {
            val q = node.qualifier ?: break
            node = q as? com.intellij.lang.javascript.psi.JSReferenceExpression ?: break
        }
        return node.referenceNameElement
    }

    private fun isXJetTestFile(name: String): Boolean {
        return name.endsWith(".test.ts") || name.endsWith(".test.tsx") ||
            name.endsWith(".test.js") || name.endsWith(".test.jsx") ||
            name.endsWith(".spec.ts") || name.endsWith(".spec.tsx") ||
            name.endsWith(".spec.js") || name.endsWith(".spec.jsx")
    }
}
