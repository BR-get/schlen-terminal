package top.schlen.terminal.agent

data class EngineRuntimeSupport(
    val supportsProot: Boolean,
    val supportsQemu: Boolean,
    val guestArchitectures: List<String> = listOf("aarch64"),
)

data class EngineSourceSpec(
    val repository: String? = null,
    val commit: String? = null,
    val buildScript: String? = null,
    val dependencyScript: String? = null,
    val artifactPath: String? = null,
)

data class EngineRegistryRecord(
    val id: String,
    val name: String,
    val runtimeSupport: EngineRuntimeSupport,
    val source: EngineSourceSpec,
    val configPaths: List<String> = emptyList(),
    val restartRequiredOnProviderChange: Boolean = true,
)

object EngineRegistryDefaults {
    val grokBuild = EngineRegistryRecord(
        id = "grok-build",
        name = "GrokBuild TUI",
        runtimeSupport = EngineRuntimeSupport(true, true),
        source = EngineSourceSpec(
            repository = "https://github.com/xai-org/grok-build",
            commit = null,
            buildScript = "scripts/build-grok-build.sh",
            dependencyScript = "scripts/install-grok-build-deps.sh",
            artifactPath = "/usr/local/bin/grok",
        ),
        configPaths = listOf("~/.grok/config.toml", "~/.grok/auth.json"),
    )

    val openCode = EngineRegistryRecord(
        id = "opencode",
        name = "OpenCode CLI",
        runtimeSupport = EngineRuntimeSupport(true, true),
        source = EngineSourceSpec(
            repository = "https://github.com/sst/opencode",
            commit = null,
            buildScript = "scripts/build-opencode.sh",
            dependencyScript = "scripts/install-opencode-deps.sh",
            artifactPath = "/usr/local/bin/opencode",
        ),
        configPaths = listOf("~/.config/opencode/opencode.json", "~/.config/opencode/opencode.jsonc"),
        restartRequiredOnProviderChange = false,
    )

    val freehand = EngineRegistryRecord(
        id = "freehand",
        name = "Freehand",
        runtimeSupport = EngineRuntimeSupport(true, true),
        source = EngineSourceSpec(
            repository = "https://github.com/microsoft/FreeHand",
            commit = null,
            buildScript = "pip install --no-cache-dir git+https://github.com/microsoft/FreeHand",
            dependencyScript = "python3 -m pip install --upgrade pip uv",
            artifactPath = "/usr/local/bin/freehand",
        ),
        configPaths = listOf(
            "~/.freehand/config.json",
            "~/.freehand/auth.json",
            "~/.freehand/AGENTS.md",
        ),
        restartRequiredOnProviderChange = true,
    )
}
