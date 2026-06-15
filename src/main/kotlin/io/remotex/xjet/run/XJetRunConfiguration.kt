package io.remotex.xjet.run

import com.intellij.execution.Executor
import com.intellij.execution.configurations.ConfigurationFactory
import com.intellij.execution.configurations.RunProfileState
import com.intellij.execution.runners.ExecutionEnvironment
import com.intellij.execution.testframework.sm.runner.SMRunnerConsolePropertiesProvider
import com.intellij.execution.testframework.sm.runner.SMTRunnerConsoleProperties
import com.intellij.javascript.nodejs.debug.NodeDebugRunConfiguration
import com.intellij.javascript.nodejs.execution.AbstractNodeTargetRunProfile
import com.intellij.javascript.nodejs.interpreter.NodeJsInterpreter
import com.intellij.javascript.nodejs.interpreter.NodeJsInterpreterRef
import com.intellij.openapi.options.SettingsEditor
import com.intellij.openapi.project.Project
import com.intellij.util.xmlb.XmlSerializer
import org.jdom.Element

/**
 * Extending [AbstractNodeTargetRunProfile] and implementing
 * [NodeDebugRunConfiguration] is what plugs us into WebStorm's
 * `node-js.run.program.runner` — the platform's runner that handles both Run
 * and Debug for any node-based test framework. Implementing
 * [SMRunnerConsolePropertiesProvider] gives us the SMTRunner test tree.
 */
class XJetRunConfiguration(
    project: Project,
    factory: ConfigurationFactory,
    name: String
) : AbstractNodeTargetRunProfile(project, factory, name),
    NodeDebugRunConfiguration,
    SMRunnerConsolePropertiesProvider {

    var settings: XJetRunSettings = XJetRunSettings()
        private set

    override val interpreter: NodeJsInterpreter
        get() = interpreterRef.resolveNotNull(project)

    private val interpreterRef: NodeJsInterpreterRef
        get() = if (settings.nodeInterpreterRef.isNotBlank())
            NodeJsInterpreterRef.create(settings.nodeInterpreterRef)
        else
            NodeJsInterpreterRef.createProjectRef()

    override fun createConfigurationEditor(): SettingsEditor<out AbstractNodeTargetRunProfile> =
        XJetSettingsEditor(project)

    override fun getState(executor: Executor, environment: ExecutionEnvironment): RunProfileState =
        XJetRunProfileState(environment, this)

    override fun createTestConsoleProperties(executor: Executor): SMTRunnerConsoleProperties =
        XJetConsoleProperties(this, executor)

    override fun writeExternal(element: Element) {
        super.writeExternal(element)
        XmlSerializer.serializeInto(settings, element)
    }

    override fun readExternal(element: Element) {
        super.readExternal(element)
        val fresh = XJetRunSettings()
        XmlSerializer.deserializeInto(fresh, element)
        settings = fresh
    }

    override fun clone(): XJetRunConfiguration {
        val cloned = super.clone() as XJetRunConfiguration
        val freshSettings = XJetRunSettings()
        freshSettings.copyFrom(this.settings)
        cloned.settings = freshSettings
        return cloned
    }

    override fun suggestedName(): String? = when (settings.scope) {
        XJetScope.ALL -> "All xJet tests"
        XJetScope.DIRECTORY -> settings.testDirPath.substringAfterLast('/').ifBlank { "xJet" }
        XJetScope.FILE -> settings.testFilePath.substringAfterLast('/')
        XJetScope.SUITE, XJetScope.TEST -> settings.testNameSegments().lastOrNull()
    }

    override fun getActionName(): String? = suggestedName()
}
