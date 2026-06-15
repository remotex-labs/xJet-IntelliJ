package io.remotex.xjet.gutter

import com.intellij.execution.lineMarker.ExecutorAction
import com.intellij.execution.lineMarker.RunLineMarkerContributor
import com.intellij.icons.AllIcons
import com.intellij.psi.PsiElement
import com.intellij.psi.util.PsiUtilCore

/**
 * Renders the green-arrow gutter next to xJet `describe` / `test` / `it` calls
 * (and their `.skip` / `.only` / `.todo` / `.failing` / `.each` variants).
 *
 * Each marker exposes every registered executor as a popup item — i.e. Run,
 * Debug, and Run with Coverage (when the coverage plugin is installed). That
 * mirrors the green-arrow behaviour of WebStorm's built-in Jest integration:
 * left-click runs, right-click (or hold) opens a popup with Debug.
 */
class XJetRunLineMarkerContributor : RunLineMarkerContributor() {

    override fun getInfo(element: PsiElement): Info? {
        if (PsiUtilCore.getElementType(element).toString() != "JS:IDENTIFIER") return null
        val info = XJetTestElementUtil.match(element) ?: return null

        val icon = when {
            "skip" in info.modifiers -> AllIcons.RunConfigurations.TestIgnored
            "todo" in info.modifiers -> AllIcons.General.TodoDefault
            info.kind == XJetTestElementUtil.Kind.TEST -> AllIcons.RunConfigurations.TestState.Run
            else -> AllIcons.RunConfigurations.TestState.Run_run
        }

        val status = when {
            "skip" in info.modifiers -> "skipped "
            "todo" in info.modifiers -> "todo "
            else -> ""
        }
        val tooltip: (PsiElement) -> String = { _ ->
            when (info.kind) {
                XJetTestElementUtil.Kind.TEST -> "Run / Debug ${status}xJet test '${info.name}'"
                XJetTestElementUtil.Kind.DESCRIBE -> "Run / Debug ${status}xJet describe '${info.name}'"
            }
        }

        return Info(icon, ExecutorAction.getActions(0), tooltip)
    }
}
