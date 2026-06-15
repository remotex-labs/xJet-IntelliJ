package io.remotex.xjet.gutter

import com.intellij.lang.javascript.psi.JSCallExpression
import com.intellij.lang.javascript.psi.JSLiteralExpression
import com.intellij.lang.javascript.psi.JSReferenceExpression
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiTreeUtil

/**
 * Recognise xJet test calls in JavaScript / TypeScript source.
 *
 * xJet exports the same globals as Jest: `test`, `it`, `describe`, plus the
 * modifiers `.skip`, `.only`, `.todo`, `.failing`, and `.each(...)`. We detect
 * the leaf identifier token (so the gutter marker pins to the call name) and
 * we extract the first argument when it's a plain string literal so the
 * producer can use it as the test description for `--filter`.
 */
object XJetTestElementUtil {

    enum class Kind(val display: String) {
        TEST("test"),
        DESCRIBE("describe");
    }

    data class CallInfo(
        val kind: Kind,
        val name: String,
        val call: JSCallExpression,
        val modifiers: Set<String> = emptySet()
    )

    private val TEST_BASES = setOf("test", "it")
    private val DESCRIBE_BASES = setOf("describe")
    private val MODIFIERS = setOf("skip", "only", "todo", "failing", "each")

    /**
     * Treat `element` as the leaf identifier of a call expression. Returns the
     * matching info or null.
     */
    fun match(element: PsiElement): CallInfo? {
        // The line-marker contributor fires for leaf tokens; the parent chain
        // is: LeafIdentifier -> JSReferenceExpression -> JSCallExpression (or
        // -> JSReferenceExpression(.modifier) -> JSCallExpression for `test.only`).
        val parent = element.parent as? JSReferenceExpression ?: return null
        // Only fire on the BASE identifier, not on `.only`/`.skip`/.... If the
        // parent ref expression has a qualifier and this element is the
        // reference name itself (e.g. `only` in `test.only`), bail — we want
        // the marker on the leftmost token.
        if (parent.qualifier != null && parent.referenceName == element.text) return null

        val base = parent.referenceName ?: return null
        val isTestBase = base in TEST_BASES
        val isDescribeBase = base in DESCRIBE_BASES
        if (!isTestBase && !isDescribeBase) return null

        // Walk to the enclosing call expression, allowing `.modifier` chains
        // and `.each(table)` invocations. Collect each `.skip`/`.only`/`.todo`
        // /`.failing`/`.each` segment as we ascend so the caller can pick
        // a status-specific gutter icon.
        val modifiers = mutableSetOf<String>()
        var node: PsiElement = parent
        while (true) {
            val next = node.parent ?: return null
            when (next) {
                is JSReferenceExpression -> {
                    val name = next.referenceName ?: return null
                    if (name !in MODIFIERS) return null
                    modifiers.add(name)
                    node = next
                }
                is JSCallExpression -> {
                    // `test.each(table)(name, fn)` — first call yields the
                    // table-bound function; second call provides the test
                    // name. Walk one more level if appropriate.
                    val call = next
                    // If the call's method expression is `test` / `test.X` /
                    // `test.X.each` we may need to ascend once more.
                    val nameArg = call.arguments.firstOrNull()
                    val name = nameArg?.let { literalText(it) }
                    // For `.each` table form, the outer call is the one with the
                    // name. Detect by checking whether method expression ends with `.each`.
                    val callee = call.methodExpression as? JSReferenceExpression
                    if (callee != null && callee.referenceName == "each") {
                        val outer = call.parent as? JSCallExpression ?: return null
                        val outerName = outer.arguments.firstOrNull()?.let { literalText(it) }
                            ?: "<each>"
                        return CallInfo(
                            kind = if (isDescribeBase) Kind.DESCRIBE else Kind.TEST,
                            name = outerName,
                            call = outer,
                            modifiers = modifiers
                        )
                    }
                    return CallInfo(
                        kind = if (isDescribeBase) Kind.DESCRIBE else Kind.TEST,
                        name = name ?: "<dynamic>",
                        call = call,
                        modifiers = modifiers
                    )
                }
                else -> return null
            }
        }
    }

    /**
     * Walk upward from `call` collecting `describe(name, ...)` ancestry, then
     * append the leaf test/describe name.
     */
    fun ancestryFor(call: JSCallExpression, leafName: String, leafKind: Kind): List<String> {
        val ancestors = ArrayList<String>()
        var cursor: PsiElement? = call.parent
        while (cursor != null) {
            val outer = PsiTreeUtil.getParentOfType(cursor, JSCallExpression::class.java, true)
                ?: break
            val info = describeName(outer)
            if (info != null) ancestors.add(info)
            cursor = outer
        }
        ancestors.reverse()
        ancestors.add(leafName)
        return ancestors
    }

    private fun describeName(call: JSCallExpression): String? {
        val methodExpr = call.methodExpression as? JSReferenceExpression ?: return null
        // Resolve the base identifier of e.g. `describe.skip` or `describe`
        val base = baseName(methodExpr) ?: return null
        if (base !in DESCRIBE_BASES) return null
        val nameArg = call.arguments.firstOrNull() ?: return null
        return literalText(nameArg)
    }

    private fun baseName(ref: JSReferenceExpression): String? {
        var node: JSReferenceExpression = ref
        while (true) {
            val qualifier = node.qualifier ?: return node.referenceName
            node = qualifier as? JSReferenceExpression ?: return null
        }
    }

    private fun literalText(expr: PsiElement): String? {
        val lit = expr as? JSLiteralExpression ?: return null
        if (!lit.isStringLiteral) return null
        return lit.stringValue
    }
}
