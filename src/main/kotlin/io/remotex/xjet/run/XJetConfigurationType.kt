package io.remotex.xjet.run

import com.intellij.execution.configurations.ConfigurationTypeBase
import com.intellij.openapi.util.NotNullLazyValue
import io.remotex.xjet.XJetIcons

class XJetConfigurationType : ConfigurationTypeBase(
    ID,
    "xJet",
    "Run xJet tests",
    NotNullLazyValue.createValue { XJetIcons.Logo }
) {
    init {
        addFactory(XJetConfigurationFactory(this))
    }

    companion object {
        const val ID = "XJetRunConfiguration"
    }
}
