package top.schlen.terminal.runtime.api

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RuntimeFoundationsTest {
    @Test
    fun engineProviderMappingsGeneratePerEngineConfig() {
        val deep = EngineProviderConfig.spec("deepseek")
        val env = EngineProviderConfig.providerEnvContent(deep, "test-key")
        assertTrue(env.contains("DEEPSEEK_API_KEY"))
        assertTrue(env.contains("OPENCODE_CONFIG=/root/.schlen/opencode-provider.json"))
        assertTrue(env.contains("GROK_CONFIG_PATH=/root/.schlen/grok-provider.toml"))
        val opencode = EngineProviderConfig.openCodeOverlayJson(deep)!!
        assertTrue(opencode.contains("\"providers\""))
        assertTrue(opencode.contains("@opencode/ai/providers/openai-compatible"))
        assertTrue(opencode.contains("https://api.deepseek.com/v1"))
        assertTrue(opencode.contains("schlen-deepseek/deepseek-chat"))
        val grok = EngineProviderConfig.grokOverlayToml(deep)!!
        assertTrue(grok.contains("[model.schlen-deepseek]"))
        assertTrue(grok.contains("env_key = \"DEEPSEEK_API_KEY\""))
        assertTrue(EngineProviderConfig.launchCommand("freehand", "deepseek").contains("--provider openai-chat"))
        assertTrue(EngineProviderConfig.launchCommand("opencode", "openai").contains("opencode"))
        assertTrue(EngineProviderConfig.launchCommand("grok-build", "openai").contains("grok"))
        assertTrue(EngineProviderConfig.openCodeOverlayJson(EngineProviderConfig.spec("anthropic")) == null)
    }

    @Test
    fun configProjectionIsAppendOnlyAndIdempotent() {
        val context = RuntimePromptContext(
            instanceId = "i1",
            runtimeType = RuntimeType.PROOT,
            distribution = "Alpine",
            architecture = Architecture.AARCH64,
        )
        val plan = AgentConfigProjectionPlanner.plan("opencode", context)
        val layer = plan.promptLayers.single()
        val first = AgentConfigProjectionPlanner.appendOnlyContent(null, layer)
        val second = AgentConfigProjectionPlanner.appendOnlyContent(first, layer)
        assertEquals(first, second)
        assertTrue(first.contains("schlen-runtime-context"))
        assertEquals(1, first.split("schlen-runtime-context").size - 1)
        assertEquals("~/.config/opencode/AGENTS.md", layer.relativePath)
    }

    @Test
    fun configProjectionPlanCoversAllThreeEngines() {
        val context = RuntimePromptContext("i1", RuntimeType.QEMU_TCG, "Alpine", Architecture.AARCH64)
        assertEquals("~/.freehand/AGENTS.md", AgentConfigProjectionPlanner.plan("freehand", context).promptLayers.single().relativePath)
        assertEquals("~/.config/opencode/AGENTS.md", AgentConfigProjectionPlanner.plan("opencode", context).promptLayers.single().relativePath)
        assertEquals("~/.grok/rules/schlen-runtime-context.md", AgentConfigProjectionPlanner.plan("grok-build", context).promptLayers.single().relativePath)
    }

    @Test
    fun packageInstallerPlanBuildsAtomicScriptAndRejectsBadArchitecture() {
        val request = SharedPackageInstallRequest(
            packageId = "opencode",
            packageVersion = "2.5.1",
            artifactFileName = "opencode-2.5.1-aarch64-musl-alpine.tar.zst",
            sha256 = "8e11c559cf02836831ea4d4c576d35dda20647cffbd75fef4c8fa3af014fe5f1",
            runtimeType = RuntimeType.QEMU_TCG,
            instanceId = "q1",
            packageTransferPath = "/tmp/opencode.tar.zst",
            requiredRootfsPackages = listOf("libstdc++"),
        )
        val plan = SharedAgentPackageInstaller.plan(request).getOrThrow()
        assertEquals("/opt/schlen/packages/opencode-2.5.1", plan.packageDir)
        assertTrue(plan.installScript.contains("checksums.sha256"))
        assertTrue(plan.installScript.contains("mv \"\$STAGE\" \"\$PKG_DIR\""))
        assertTrue(plan.installScript.contains("sh install.sh"))
        assertEquals(listOf("libstdc++"), plan.requiredRootfsPackages)

        val bad = request.copy(architecture = "x86_64")
        assertTrue(SharedAgentPackageInstaller.plan(bad).isFailure)
        val traversal = request.copy(artifactFileName = "../evil.tar.zst")
        assertTrue(SharedAgentPackageInstaller.plan(traversal).isFailure)
    }

    @Test
    fun sshRoutesSupportAuthorizationAndProvisioning() {
        val table = SshRouteTable()
        val plan = SshProvisioningPlanner.plan(
            SshProvisionRequest(
                instanceId = "q1",
                runtimeType = RuntimeType.QEMU_TCG,
                publicKeyRef = "app-key",
                publicKey = "ssh-ed25519 AAAA test@example",
                preferredPort = 22222,
            ),
            table,
        )
        assertEquals(22222, plan.route.hostPort)
        assertTrue(plan.hostForwardArguments.any { it.contains("hostfwd=tcp:127.0.0.1:22222-:22") })
        assertTrue(plan.authorizedKeysContent!!.endsWith("\n"))
        table.markHealthy("q1", true)
        assertNotNull(table.connectionInfo("q1"))
        table.setAuthorized("q1", false)
        assertNull(table.connectionInfo("q1"))
        val proot = SshProvisioningPlanner.plan(
            SshProvisionRequest("p1", RuntimeType.PROOT, "app-key"),
            table,
        )
        assertTrue(proot.hostForwardArguments.isEmpty())
        assertEquals(proot.route.hostPort, proot.sshdListenPort)
        assertFalse(proot.route.hostPort == plan.route.hostPort)
    }

    @Test
    fun resourceParsersAndMonitorEvaluateThresholds() {
        val first = ProcStatParser.parseCpuLine("cpu  100 0 100 800 0 0 0 0 0 0")!!
        val second = ProcStatParser.parseCpuLine("cpu  200 0 200 900 0 0 0 0 0 0")!!
        assertEquals(66.67, ProcStatParser.cpuPercent(first, second), 0.05)
        val memory = MeminfoParser.parse("MemTotal: 2048000 kB\nMemFree: 200000 kB\nMemAvailable: 1024000 kB\n")!!
        assertEquals(2000, memory.totalMb)
        assertEquals(1000, memory.availableMb)
        assertEquals(50.0, memory.usedPercent, 0.01)

        val monitor = ResourceMonitor(historyLimit = 2)
        val sample = ResourceSample("q1", RuntimeType.QEMU_TCG, 96.0, 1900, 2000, 10, 100, 3, 1000L)
        assertEquals(ResourceAlertLevel.CRITICAL, monitor.record(sample).level)
        monitor.record(sample.copy(cpuPercent = 10.0, memoryUsedMb = 1000, timestampMs = 2000L))
        monitor.record(sample.copy(cpuPercent = 20.0, memoryUsedMb = 1000, timestampMs = 3000L))
        assertEquals(2, monitor.history("q1").size)
        assertEquals(3000L, monitor.latest("q1")!!.timestampMs)
    }

    @Test
    fun snapshotPlannerRequiresStoppedInstanceAndSafePaths() {
        val file = SnapshotFileEntry("rootfs/etc/hostname", "a".repeat(64), 12, false)
        val running = SnapshotRequest(
            id = "snap1",
            scope = SnapshotScope.INSTANCE,
            targetId = "q1",
            runtimeType = RuntimeType.QEMU_TCG,
            instanceRunning = true,
            files = listOf(file),
        )
        val denied = SnapshotPlanner.plan(running)
        assertFalse(denied.allowed)
        assertTrue(denied.blockers.any { it.contains("powered off") })

        val stopped = SnapshotPlanner.plan(running.copy(instanceRunning = false))
        assertTrue(stopped.allowed)
        assertEquals(listOf("verify instance stopped or snapshot-consistent", "collect and hash files", "apply credential policy: mask", "write manifest and checksums", "mark snapshot completed"), stopped.steps)

        val traversal = SnapshotPlanner.plan(running.copy(instanceRunning = false, files = listOf(file.copy(relativePath = "../secret"))))
        assertFalse(traversal.allowed)

        val auth = SnapshotFileEntry("home/root/.freehand/auth.json", "b".repeat(64), 20, false)
        val sensitive = SnapshotPlanner.plan(running.copy(instanceRunning = false, files = listOf(auth)))
        assertTrue(sensitive.manifest.files.single().redacted)
        assertFalse(sensitive.allowed)
    }

    @Test
    fun snapshotRestoreValidatesPackagesAndCrossRuntimeRules() {
        val manifest = SnapshotManifest(
            id = "snap2",
            scope = SnapshotScope.INSTANCE,
            targetId = "q1",
            createdAtMs = 1L,
            runtimeType = RuntimeType.QEMU_TCG,
            packageRefs = listOf("opencode-2.5.1"),
            files = listOf(SnapshotFileEntry("rootfs/etc/hostname", "a".repeat(64), 12)),
        )
        assertTrue(SnapshotPlanner.validateRestore(manifest, RuntimeType.QEMU_TCG, setOf("opencode-2.5.1")).isEmpty())
        assertTrue(SnapshotPlanner.validateRestore(manifest, RuntimeType.PROOT, emptySet()).any { it.contains("missing packages") })
        val noPackages = manifest.copy(packageRefs = emptyList())
        assertTrue(SnapshotPlanner.validateRestore(noPackages, RuntimeType.PROOT, emptySet()).any { it.contains("cross-runtime") })
        val registry = SnapshotRegistry()
        registry.put(manifest)
        assertEquals(SnapshotState.COMPLETED, registry.updateState("snap2", SnapshotState.COMPLETED)!!.state)
        assertEquals(1, registry.list(SnapshotScope.INSTANCE).size)
    }
}
