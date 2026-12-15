package top.schlen.terminal.runtime.api

data class ProviderSpec(
    val provider: String,
    val displayName: String,
    val envVar: String,
    val baseUrl: String,
    val modelId: String,
    val modelDisplayName: String,
    val openCodeProviderId: String,
    val grokModelKey: String,
)

object EngineProviderConfig {
    const val PROVIDER_ENV_PATH = "/root/.schlen/provider.env"
    const val OPENCODE_CONFIG_PATH = "/root/.schlen/opencode-provider.json"
    const val GROK_CONFIG_PATH = "/root/.schlen/grok-provider.toml"

    fun spec(provider: String): ProviderSpec {
        return when (provider.lowercase()) {
            "openai" -> ProviderSpec(
                provider = "openai",
                displayName = "OpenAI",
                envVar = "OPENAI_API_KEY",
                baseUrl = "https://api.openai.com/v1",
                modelId = "gpt-4o-mini",
                modelDisplayName = "GPT-4o mini",
                openCodeProviderId = "schlen-openai",
                grokModelKey = "schlen-openai",
            )
            "anthropic" -> ProviderSpec(
                provider = "anthropic",
                displayName = "Anthropic",
                envVar = "ANTHROPIC_API_KEY",
                baseUrl = "https://api.anthropic.com",
                modelId = "claude-sonnet-4-5",
                modelDisplayName = "Claude Sonnet",
                openCodeProviderId = "anthropic",
                grokModelKey = "schlen-anthropic",
            )
            else -> ProviderSpec(
                provider = "deepseek",
                displayName = "DeepSeek",
                envVar = "DEEPSEEK_API_KEY",
                baseUrl = "https://api.deepseek.com/v1",
                modelId = "deepseek-chat",
                modelDisplayName = "DeepSeek Chat",
                openCodeProviderId = "schlen-deepseek",
                grokModelKey = "schlen-deepseek",
            )
        }
    }

    fun providerEnvContent(spec: ProviderSpec, apiKey: String): String {
        val escaped = apiKey.replace("'", "'\\''")
        return buildString {
            appendLine("export ${spec.envVar}='$escaped'")
            appendLine("export OPENCODE_CONFIG=$OPENCODE_CONFIG_PATH")
            appendLine("export GROK_CONFIG_PATH=$GROK_CONFIG_PATH")
        }
    }

    fun openCodeOverlayJson(spec: ProviderSpec): String? {
        if (spec.provider == "anthropic") return null
        val modelRef = "${spec.openCodeProviderId}/${spec.modelId}"
        return """
            {
              "${'$'}schema": "https://opencode.ai/config.json",
              "model": "$modelRef",
              "providers": {
                "${spec.openCodeProviderId}": {
                  "name": "${spec.displayName}",
                  "env": ["${spec.envVar}"],
                  "package": "@opencode/ai/providers/openai-compatible",
                  "settings": { "baseURL": "${spec.baseUrl}" },
                  "models": {
                    "${spec.modelId}": { "name": "${spec.modelDisplayName}" }
                  }
                }
              }
            }
        """.trimIndent() + "\n"
    }

    fun grokOverlayToml(spec: ProviderSpec): String? {
        if (spec.provider == "anthropic") return null
        return buildString {
            appendLine("[models]")
            appendLine("default = \"${spec.grokModelKey}\"")
            appendLine()
            appendLine("[model.${spec.grokModelKey}]")
            appendLine("model = \"${spec.modelId}\"")
            appendLine("base_url = \"${spec.baseUrl}\"")
            appendLine("name = \"${spec.displayName} ${spec.modelDisplayName}\"")
            appendLine("env_key = \"${spec.envVar}\"")
        }
    }

    fun launchCommand(engineId: String, provider: String): String {
        val spec = spec(provider)
        val prefix = ". $PROVIDER_ENV_PATH 2>/dev/null || true; "
        return when (engineId) {
            "freehand" -> when (spec.provider) {
                "anthropic" -> prefix + "freehand --provider anthropic --api-key-env ANTHROPIC_API_KEY"
                else -> prefix + "freehand --provider openai-chat --api-base ${spec.baseUrl} --model ${spec.modelId} --api-key-env ${spec.envVar}"
            }
            "opencode" -> prefix + "opencode"
            "grok-build", "grok" -> prefix + "grok"
            else -> throw IllegalArgumentException("unsupported engine: $engineId")
        }
    }
}
