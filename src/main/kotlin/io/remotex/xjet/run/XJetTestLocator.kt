package io.remotex.xjet.run

import com.intellij.execution.Location
import com.intellij.execution.PsiLocation
import com.intellij.execution.testframework.sm.runner.SMTestLocator
import com.intellij.openapi.project.Project
import com.intellij.openapi.vfs.LocalFileSystem
import com.intellij.psi.PsiManager
import com.intellij.psi.search.GlobalSearchScope

/**
 * Resolves locationHint URLs emitted by the bundled reporter (`file://<absolute-path>`)
 * back to PSI elements so clicks in the test tree jump to source.
 */
object XJetTestLocator : SMTestLocator {

    override fun getLocation(
        protocol: String,
        path: String,
        project: Project,
        scope: GlobalSearchScope
    ): List<Location<*>> {
        if (protocol != "file") return emptyList()
        // path is the absolute file path; line/col not currently embedded (xJet
        // gives file paths per suite/describe, not per-test line).
        val vf = LocalFileSystem.getInstance().findFileByPath(path) ?: return emptyList()
        val psi = PsiManager.getInstance(project).findFile(vf) ?: return emptyList()
        return listOf(PsiLocation.fromPsiElement(psi))
    }
}
