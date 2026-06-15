package io.remotex.xjet.run

import com.intellij.execution.DefaultExecutionResult
import com.intellij.execution.ExecutionException
import com.intellij.execution.ExecutionResult
import com.intellij.execution.executors.DefaultDebugExecutor
import com.intellij.execution.executors.DefaultRunExecutor
import com.intellij.execution.process.ProcessHandler
import com.intellij.execution.process.ProcessTerminatedListener
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.testframework.sm.SMTestRunnerConnectionUtil
import com.intellij.execution.testframework.sm.runner.ui.SMTRunnerConsoleView
import com.intellij.javascript.debugger.CommandLineDebugConfigurator
import com.intellij.javascript.nodejs.execution.NodeBaseRunProfileState
import com.intellij.javascript.nodejs.execution.NodeTargetRun
import com.intellij.javascript.nodejs.execution.NodeTargetRunOptions

/**
 * Plugs into WebStorm's `node-js.run.program.runner`.
 *
 * For a Run invocation the platform passes `configurator == null`; for Debug
 * it passes a non-null configurator that injects `--inspect-brk` and attaches
 * Chrome DevTools to the child node process automatically — no manual port
 * juggling required.
 */
class XJetRunProfileState(
    private val environment: ExecutionEnvironment,
    private val config: XJetRunConfiguration
) : NodeBaseRunProfileState {

    @Throws(ExecutionException::class)
    override fun startProcess(configurator: CommandLineDebugConfigurator?): ProcessHandler {
        val interpreter = config.interpreter
        val options = NodeTargetRunOptions.of(
            NodeTargetRunOptions.shouldUsePtyForTestRunners(),
            config
        )
        val setup = interpreter.createTargetRunSetup(environment.project, options)
        val targetRun = NodeTargetRun(interpreter, environment.project, configurator, options, setup)

        val reporter = XJetReporterAsset.extract()
        XJetCommandLineBuilder.configure(targetRun, config.settings, reporter)

        val handler = targetRun.startProcess()
        ProcessTerminatedListener.attach(handler)
        return handler
    }

    override fun createExecutionResult(processHandler: ProcessHandler): ExecutionResult {
        val executor = when (environment.executor.id) {
            DefaultDebugExecutor.EXECUTOR_ID -> environment.executor
            else -> DefaultRunExecutor.getRunExecutorInstance()
        }
        val props = XJetConsoleProperties(config, executor)
        val console = SMTRunnerConsoleView(props)
        SMTestRunnerConnectionUtil.initConsoleView(console, "xJet")
        // Replace the default tree renderer so skip/todo tests get distinct
        // icons. The reporter tags those nodes with `metainfo=xjet:skip|todo`
        // and [XJetTestTreeRenderer] reads that tag to swap the icon.
        console.resultsViewer?.treeView?.cellRenderer = XJetTestTreeRenderer(props)
        console.attachToProcess(processHandler)
        return DefaultExecutionResult(console, processHandler)
    }
}
