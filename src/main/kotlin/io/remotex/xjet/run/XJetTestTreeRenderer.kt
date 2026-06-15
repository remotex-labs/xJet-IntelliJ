package io.remotex.xjet.run

import com.intellij.execution.testframework.TestConsoleProperties
import com.intellij.execution.testframework.sm.runner.SMTRunnerNodeDescriptor
import com.intellij.execution.testframework.sm.runner.ui.TestTreeRenderer
import com.intellij.icons.AllIcons
import javax.swing.JTree
import javax.swing.tree.DefaultMutableTreeNode

/**
 * Swap the standard `IGNORED_ICON` for skip/todo when the proxy carries the
 * matching metainfo tag emitted by xjet-intellij-reporter.js. Everything else
 * delegates to the default [TestTreeRenderer].
 */
class XJetTestTreeRenderer(props: TestConsoleProperties) : TestTreeRenderer(props) {

    override fun customizeCellRenderer(
        tree: JTree,
        value: Any?,
        selected: Boolean,
        expanded: Boolean,
        leaf: Boolean,
        row: Int,
        hasFocus: Boolean
    ) {
        super.customizeCellRenderer(tree, value, selected, expanded, leaf, row, hasFocus)

        val node = value as? DefaultMutableTreeNode ?: return
        val descriptor = node.userObject as? SMTRunnerNodeDescriptor ?: return
        val proxy = descriptor.element ?: return
        when (proxy.metainfo) {
            "xjet:skip" -> icon = AllIcons.RunConfigurations.TestIgnored
            "xjet:todo" -> icon = AllIcons.General.TodoDefault
        }
    }
}
