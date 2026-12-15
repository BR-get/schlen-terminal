package top.schlen.terminal.runtime.api

data class ProjectedConfigFile(
    val relativePath: String,
    val content: String,
    val mode: Int = MODE_PRIVATE_FILE,
) {
    companion object {
        const val MODE_PRIVATE_FILE = 384 // 0600
        const val MODE_PUBLIC_READ = 420 // 0644
    }
}

data class PromptLayerProjection(
    val id: String,
    val relativePath: String,
    val content: String,
    val marker: String = "schlen-runtime-context",
    val appendToExisting: Boolean = true,
)

data class ConfigProjectionPlan(
    val agentId: String,
    val instanceId: String,
    val runtimeType: RuntimeType,
    val directories: List<String>,
    val files: List<ProjectedConfigFile>,
    val promptLayers: List<PromptLayerProjection>,
)

data class RuntimePromptContext(
    val instanceId: String,
    val runtimeType: RuntimeType,
    val distribution: String,
    val architecture: Architecture,
    val workspacePath: String = "/workspace",
    val migratedFromInstanceId: String? = null,
)

object AgentConfigProjectionPlanner {
    private const val PROMPT_LAYER_ID = "schlen-runtime-context"
    private const val PROMPT_MARKER = "schlen-runtime-context"

    fun plan(agentId: String, context: RuntimePromptContext): ConfigProjectionPlan {
        val layer = runtimeContextText(context)
        val instance = context.instanceId
        val runtime = context.runtimeType
        return when (agentId) {
            "freehand" -> ConfigProjectionPlan(
                agentId = agentId,
                instanceId = instance,
                runtimeType = runtime,
                directories = listOf("/root/.freehand", "/root/.freehand/sessions"),
                files = listOf(
                    ProjectedConfigFile("~/.freehand/config.json", "{}"),
                ),
                promptLayers = listOf(
                    PromptLayerProjection(
                        id = PROMPT_LAYER_ID,
                        relativePath = "~/.freehand/AGENTS.md",
                        content = layer,
                        marker = PROMPT_MARKER,
                        appendToExisting = true,
                    ),
                ),
            )
            "opencode" -> ConfigProjectionPlan(
                agentId = agentId,
                instanceId = instance,
                runtimeType = runtime,
                directories = listOf("/root/.config/opencode"),
                files = listOf(
                    ProjectedConfigFile("~/.config/opencode/opencode.json", "{}"),
                ),
                promptLayers = listOf(
                    PromptLayerProjection(
                        id = PROMPT_LAYER_ID,
                        relativePath = "~/.config/opencode/AGENTS.md",
                        content = layer,
                        marker = PROMPT_MARKER,
                        appendToExisting = true,
                    ),
                ),
            )
            "grok-build" -> ConfigProjectionPlan(
                agentId = agentId,
                instanceId = instance,
                runtimeType = runtime,
                directories = listOf("/root/.grok", "/root/.grok/rules"),
                files = listOf(
                    ProjectedConfigFile("~/.grok/config.toml", ""),
                ),
                promptLayers = listOf(
                    PromptLayerProjection(
                        id = PROMPT_LAYER_ID,
                        relativePath = "~/.grok/rules/schlen-runtime-context.md",
                        content = layer,
                        marker = PROMPT_MARKER,
                        appendToExisting = false,
                    ),
                ),
            )
            else -> throw IllegalArgumentException("Unsupported agent: $agentId")
        }
    }

    fun runtimeContextText(context: RuntimePromptContext): String = buildString {
        appendLine("You are running inside a Schlen Terminal container instance.")
        appendLine("Instance: ${context.instanceId}")
        appendLine("Runtime: ${context.runtimeType.name}")
        appendLine("Distribution: ${context.distribution}")
        appendLine("Architecture: ${context.architecture.name}")
        appendLine("Workspace: ${context.workspacePath}")
        if (context.migratedFromInstanceId != null) {
            appendLine("This session was migrated from instance ${context.migratedFromInstanceId}.")
        }
        append("Use the workspace and runtime paths provided by the instance context.\n")
        append("Do not assume host-specific paths or services that are not advertised.")
    }

    fun appendOnlyContent(existing: String?, layer: PromptLayerProjection): String {
        if (existing != null && existing.contains(layer.marker)) return existing
        val prefix = when {
            existing.isNullOrEmpty() -> ""
            existing.endsWith("\n") -> "\n"
            else -> "\n\n"
        }
        return buildString {
            append(existing.orEmpty())
            append(prefix)
            if (layer.appendToExisting) {
                append("<!-- ${layer.marker} -->\n")
                append(layer.content.trimEnd())
                append('\n')
            } else {
                append(layer.content.trimEnd())
                append('\n')
            }
        }
    }

    fun projectFiles(
        existing: Map<String, String>,
        plan: ConfigProjectionPlan,
        overwriteConfigFiles: Boolean = false,
    ): Map<String, String> {
        val result = linkedMapOf<String, String>()
        result.putAll(existing)
        plan.files.forEach { file ->
            if (overwriteConfigFiles || file.relativePath !in result) {
                result[file.relativePath] = file.content
            }
        }
        plan.promptLayers.forEach { layer ->
            val current = result[layer.relativePath]
            result[layer.relativePath] = if (layer.appendToExisting) {
                appendOnlyContent(current, layer)
            } else {
                buildString {
                    append("<!-- ${layer.marker} -->\n")
                    append(layer.content.trimEnd())
                    append('\n')
                }
            }
        }
        return result
    }

    fun resolveHomePath(homeDir: String, relativePath: String): String {
        val normalizedHome = homeDir.trimEnd('/')
        return if (relativePath.startsWith("~/")) {
            "$normalizedHome/${relativePath.removePrefix("~/")}"
        } else {
            relativePath
        }
    }
}
