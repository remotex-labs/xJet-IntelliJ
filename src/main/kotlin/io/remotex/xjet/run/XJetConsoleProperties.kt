package io.remotex.xjet.run

import com.intellij.execution.Executor
import com.intellij.execution.testframework.TestConsoleProperties
import com.intellij.execution.testframework.actions.AbstractRerunFailedTestsAction
import com.intellij.execution.testframework.sm.SMTestRunnerConnectionUtil
import com.intellij.execution.testframework.sm.runner.SMTRunnerConsoleProperties
import com.intellij.execution.testframework.sm.runner.SMTestLocator
import com.intellij.execution.testframework.ui.BaseTestsOutputConsoleView
import com.intellij.execution.ui.ConsoleView

class XJetConsoleProperties(
    config: XJetRunConfiguration,
    executor: Executor
) : SMTRunnerConsoleProperties(config, "xJet", executor) {

    init {
        isUsePredefinedMessageFilter = true
        setIfUndefined(TestConsoleProperties.HIDE_PASSED_TESTS, false)
        setIfUndefined(TestConsoleProperties.OPEN_FAILURE_LINE, true)
        setIfUndefined(TestConsoleProperties.SCROLL_TO_SOURCE, true)
        setIdBasedTestTree(true)
    }

    override fun getTestLocator(): SMTestLocator = XJetTestLocator

    override fun createRerunFailedTestsAction(consoleView: ConsoleView): AbstractRerunFailedTestsAction? {
        // SMTRunner provides a default "rerun failed tests" by inspecting the
        // tree; for the MVP we lean on its built-in implementation.
        return null
    }

    companion object {
        fun attach(
            config: XJetRunConfiguration,
            executor: Executor,
            consoleView: BaseTestsOutputConsoleView
        ) {
            SMTestRunnerConnectionUtil.initConsoleView(
                consoleView as com.intellij.execution.testframework.sm.runner.ui.SMTRunnerConsoleView,
                "xJet"
            )
        }
    }
}
