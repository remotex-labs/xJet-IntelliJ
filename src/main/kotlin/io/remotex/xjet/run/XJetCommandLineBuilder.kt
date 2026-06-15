package io.remotex.xjet.run

import com.intellij.execution.ExecutionException
import com.intellij.execution.configuration.EnvironmentVariablesData
import com.intellij.javascript.nodejs.execution.NodeTargetRun
import com.intellij.openapi.util.SystemInfo
import com.intellij.openapi.util.io.FileUtil
import java.nio.file.Files
import java.nio.file.Path

/**
 * Translates an [XJetRunSettings] into arguments on a [NodeTargetRun]. Caller
 * is responsible for constructing the [NodeTargetRun] (which carries the
 * interpreter, debug configurator, and PTY options) and for invoking
 * [NodeTargetRun.startProcess].
 */
object XJetCommandLineBuilder {

    @Throws(ExecutionException::class)
    fun configure(
        targetRun: NodeTargetRun,
        settings: XJetRunSettings,
        reporterPath: Path
    ) {
        val workingDir = resolveWorkingDir(settings, targetRun)
        val xjetEntry = resolveXJetEntry(workingDir, settings)

        val builder = targetRun.commandLineBuilder
        builder.setWorkingDirectory(workingDir.toString())

        // Node options (e.g. --experimental-vm-modules) — added before the script
        // so they apply to the node process itself.
        if (settings.nodeOptions.isNotBlank()) {
            targetRun.addNodeOptionsWithExpandedMacros(false, settings.nodeOptions)
        }

        // Script + args
        builder.addParameter(targetRun.path(xjetEntry))
        builder.addParameter("--reporter")
        builder.addParameter(targetRun.path(reporterPath))

        if (settings.configPath.isNotBlank()) {
            builder.addParameter("--config")
            builder.addParameter(settings.configPath)
        }

        when (settings.scope) {
            XJetScope.ALL -> { /* no extra args */ }
            XJetScope.DIRECTORY -> {
                if (settings.testDirPath.isNotBlank()) {
                    builder.addParameter("--suites")
                    // xJet uses globs internally; passing a directory is
                    // equivalent to `<dir>/**/*.{test,spec}.{ts,js,…}` because
                    // the framework's default `files` glob picks up the rest.
                    builder.addParameter(settings.testDirPath.trimEnd('/') + "/**")
                }
            }
            XJetScope.FILE -> {
                if (settings.testFilePath.isNotBlank()) {
                    builder.addParameter("--suites")
                    builder.addParameter(settings.testFilePath)
                }
            }
            XJetScope.SUITE, XJetScope.TEST -> {
                if (settings.testFilePath.isNotBlank()) {
                    builder.addParameter("--suites")
                    builder.addParameter(settings.testFilePath)
                }
                for (filter in XJetTestFilter.toFilterArgs(settings.testNameSegments())) {
                    builder.addParameter("--filter")
                    builder.addParameter("\"$filter\"")
                }
            }
        }

        if (settings.watch) {
            builder.addParameter("--watch")
        }

        if (settings.xjetOptions.isNotBlank()) {
            for (token in com.intellij.execution.configurations.ParametersList.parse(settings.xjetOptions)) {
                builder.addParameter(token)
            }
        }

        // Environment
        val envData = EnvironmentVariablesData.create(settings.envs, settings.passParentEnvs)
        targetRun.envData = envData
        builder.addEnvironmentVariable("NO_COLOR", "1")
        builder.addEnvironmentVariable("FORCE_COLOR", "0")
    }

    private fun resolveWorkingDir(settings: XJetRunSettings, targetRun: NodeTargetRun): Path {
        val raw = settings.workingDir.ifBlank { targetRun.project.basePath ?: "" }
        if (raw.isBlank()) throw ExecutionException("Working directory is not set")
        return Path.of(FileUtil.toSystemDependentName(raw))
    }

    @Throws(ExecutionException::class)
    private fun resolveXJetEntry(workingDir: Path, settings: XJetRunSettings): Path {
        if (settings.xjetPackageDir.isNotBlank()) {
            val dir = Path.of(settings.xjetPackageDir)
            val entry = dir.resolve("dist").resolve("bash.js")
            if (Files.isRegularFile(entry)) return entry
            if (Files.isRegularFile(dir)) return dir
        }
        val packaged = workingDir.resolve("node_modules")
            .resolve("@remotex-labs").resolve("xjet").resolve("dist").resolve("bash.js")
        if (Files.isRegularFile(packaged)) return packaged

        val binName = if (SystemInfo.isWindows) "xjet.cmd" else "xjet"
        val bin = workingDir.resolve("node_modules").resolve(".bin").resolve(binName)
        if (Files.isRegularFile(bin)) return bin

        throw ExecutionException(
            "Could not locate xJet in $workingDir/node_modules. Install with " +
                "`npm install --save-dev @remotex-labs/xjet` or set the xJet package directory in the run configuration."
        )
    }
}
