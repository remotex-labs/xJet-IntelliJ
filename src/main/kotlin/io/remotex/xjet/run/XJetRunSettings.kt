package io.remotex.xjet.run

import com.intellij.util.xmlb.annotations.OptionTag

class XJetRunSettings {
    @OptionTag var nodeInterpreterRef: String = ""
    @OptionTag var nodeOptions: String = ""
    @OptionTag var workingDir: String = ""
    @OptionTag var xjetPackageDir: String = ""
    @OptionTag var configPath: String = ""
    @OptionTag var xjetOptions: String = ""

    @OptionTag var scope: XJetScope = XJetScope.ALL
    @OptionTag var testDirPath: String = ""
    @OptionTag var testFilePath: String = ""

    // Ancestry segments + leaf description joined by SEP. SEP is a multi-char
    // marker rather than a control char so the value survives XML attribute
    // persistence (IDEA stores run configs as XML; control chars are forbidden).
    @OptionTag var testNamePath: String = ""

    @OptionTag var watch: Boolean = false
    @OptionTag var passParentEnvs: Boolean = true
    @OptionTag var envs: MutableMap<String, String> = mutableMapOf()

    fun copyFrom(other: XJetRunSettings) {
        nodeInterpreterRef = other.nodeInterpreterRef
        nodeOptions = other.nodeOptions
        workingDir = other.workingDir
        xjetPackageDir = other.xjetPackageDir
        configPath = other.configPath
        xjetOptions = other.xjetOptions
        scope = other.scope
        testDirPath = other.testDirPath
        testFilePath = other.testFilePath
        testNamePath = other.testNamePath
        watch = other.watch
        passParentEnvs = other.passParentEnvs
        envs = other.envs.toMutableMap()
    }

    fun testNameSegments(): List<String> =
        if (testNamePath.isEmpty()) emptyList() else testNamePath.split(SEP)

    fun setTestNameSegments(segments: List<String>) {
        testNamePath = segments.joinToString(SEP)
    }

    companion object {
        const val SEP = ":::"
    }
}
