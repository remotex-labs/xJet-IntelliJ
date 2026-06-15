package io.remotex.xjet.run

import com.intellij.execution.configurations.ConfigurationFactory
import com.intellij.execution.configurations.ConfigurationType
import com.intellij.execution.configurations.RunConfiguration
import com.intellij.openapi.project.Project

class XJetConfigurationFactory(type: ConfigurationType) : ConfigurationFactory(type) {
    override fun getId(): String = "XJet"

    override fun createTemplateConfiguration(project: Project): RunConfiguration =
        XJetRunConfiguration(project, this, "xJet")
}
