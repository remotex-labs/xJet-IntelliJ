package io.remotex.xjet.run

import com.intellij.openapi.application.PathManager
import java.io.IOException
import java.nio.file.Files
import java.nio.file.Path
import java.nio.file.StandardCopyOption

object XJetReporterAsset {

    private const val RESOURCE_PATH = "/reporter/xjet-intellij-reporter.js"
    private const val OUTPUT_NAME = "xjet-intellij-reporter.js"

    fun extract(): Path {
        val targetDir = Path.of(PathManager.getSystemPath(), "xJet-IntelliJ")
        Files.createDirectories(targetDir)
        val target = targetDir.resolve(OUTPUT_NAME)

        val bytes = javaClass.getResourceAsStream(RESOURCE_PATH)?.use { it.readAllBytes() }
            ?: throw IOException("xJet reporter resource not found: $RESOURCE_PATH")

        // Idempotent: only rewrite if contents differ (avoids invalidating xJet's
        // esbuild cache between runs).
        val needsWrite = !Files.exists(target) ||
            !bytes.contentEquals(Files.readAllBytes(target))
        if (needsWrite) {
            val tmp = Files.createTempFile(targetDir, "reporter-", ".js")
            Files.write(tmp, bytes)
            Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE)
        }

        return target
    }
}
