package top.schlen.terminal.runtime

import top.schlen.terminal.runtime.api.AgentConfigProjectionPlanner
import top.schlen.terminal.runtime.api.Architecture
import top.schlen.terminal.runtime.api.RuntimePromptContext
import top.schlen.terminal.runtime.api.RuntimeType
import java.io.File

class ConfigProjectionExecutor {
    fun apply(
        rootfsPath: String,
        instanceId: String,
        agentId: String,
        runtimeType: RuntimeType = RuntimeType.PROOT,
        distribution: String = "Alpine",
    ): List<String> {
        val rootfs = File(rootfsPath)
        if (!rootfs.isDirectory) throw IllegalArgumentException("rootfs not found: $rootfsPath")
        val home = File(rootfs, "root")
        val context = RuntimePromptContext(
            instanceId = instanceId,
            runtimeType = runtimeType,
            distribution = distribution,
            architecture = Architecture.AARCH64,
        )
        val plan = AgentConfigProjectionPlanner.plan(agentId, context)
        plan.directories.forEach { dir ->
            val rel = dir.trimStart('/')
            File(rootfs, rel).mkdirs()
        }
        val existing = linkedMapOf<String, String>()
        val paths = (plan.files.map { it.relativePath } + plan.promptLayers.map { it.relativePath }).distinct()
        paths.forEach { rel ->
            val target = resolveHomeFile(home, rel)
            if (target.exists() && target.isFile) existing[rel] = target.readText()
        }
        val projected = AgentConfigProjectionPlanner.projectFiles(existing, plan, overwriteConfigFiles = false)
        val written = mutableListOf<String>()
        plan.files.forEach { file ->
            val target = resolveHomeFile(home, file.relativePath)
            if (!target.exists() || target.length() == 0L) {
                target.parentFile?.mkdirs()
                target.writeText(projected[file.relativePath] ?: file.content)
                target.setReadable(true, false)
                target.setWritable(true, true)
            }
        }
        plan.promptLayers.forEach { layer ->
            val target = resolveHomeFile(home, layer.relativePath)
            target.parentFile?.mkdirs()
            target.writeText(projected[layer.relativePath] ?: "")
            written += "/root/${layer.relativePath.removePrefix("~/")}"
        }
        return written
    }

    private fun resolveHomeFile(home: File, relativePath: String): File {
        val rel = relativePath.removePrefix("~/")
        return File(home, rel)
    }
}
