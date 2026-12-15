package top.schlen.terminal.runtime

import org.json.JSONArray
import org.json.JSONObject
import top.schlen.terminal.ipc.*
import top.schlen.terminal.qemu.QemuSessionManager
import top.schlen.terminal.runtime.api.ResourceMonitor
import top.schlen.terminal.runtime.api.RuntimeType
import java.io.File
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicLong

class RuntimeServiceStub(private val application: android.app.Application) : IRuntimeService.Stub() {
    private val stateVersion = AtomicLong(0)
    private val pty = PtySessionManager()
    private val qemu = QemuSessionManager(application)
    private val rootfs = AlpineRootfsManager(application)
    @Volatile
    private var qemuActive = false

    private val operations = OperationRegistry()
    private val instances = RuntimeInstanceManager(application)
    private val configProjection = ConfigProjectionExecutor()
    private val sshRoutes = SshRouteManager()
    private val snapshots = SnapshotManager(application)
    private val resourceMonitor = ResourceMonitor()
    private val resourceSampler = LocalResourceSampler(application)
    private val executor = Executors.newSingleThreadExecutor()
    private val packages = SharedPackageManager(
        application,
        application.applicationInfo.nativeLibraryDir,
        rootfs.path(),
    )

    init {
        pty.nativeLibraryDir = application.applicationInfo.nativeLibraryDir
        if (rootfs.isInstalled()) {
            rootfs.ensureRuntimeConfig()
            pty.rootfsPath = rootfs.path()
        }
    }

    override fun getProtocolVersion(): ProtocolVersion = buildProtocolVersion()

    override fun getRuntimeCapabilities(): RuntimeCapabilities = buildRuntimeCapabilities()

    override fun syncRuntimeState(version: Long): RuntimeSnapshotMeta {
        if (version != stateVersion.get()) stateVersion.incrementAndGet()
        val activeId = if (qemuActive) "qemu-default" else "default"
        val rt = if (qemuActive) RuntimeType.QEMU_TCG else RuntimeType.PROOT
        resourceSampler.sample(activeId, rt, if (qemuActive) 1 else 2)?.let { resourceMonitor.record(it) }
        val sessionCount = if (qemuActive || ptyOpen) 1 else 0
        return RuntimeSnapshotMeta(
            stateVersion.get(),
            instances.page().totalHint,
            sessionCount,
            operations.count(),
            snapshots.count(),
            buildProtocolVersion(),
            buildRuntimeCapabilities(),
        )
    }

    private var ptyOpen = false

    private fun buildProtocolVersion() = ProtocolVersion(1, 0, 0, 1, android.os.Bundle())

    private fun buildRuntimeCapabilities() = RuntimeCapabilities(
        android.os.Bundle(),
        listOf("open-shell", "system-pty", "install-agent-package", "config-projection", "ssh-routes", "snapshots"),
        emptyList<String>(),
        64 * 1024,
        64 * 1024,
        false,
        false,
    )

    override fun listInstances(page: PageRequest?): InstancePage = instances.page()

    override fun createInstance(request: CreateInstanceRequest?): OperationHandle {
        val op = operations.create("createInstance", "instance", request?.name ?: "instance")
        val created = instances.create(
            request?.name ?: "",
            request?.distro ?: "Alpine",
            request?.environmentProfileRef,
        )
        operations.complete(op.id, "Instance ${created.id} created", created.id)
        stateVersion.incrementAndGet()
        return OperationHandle(op.id)
    }

    override fun deleteInstance(instanceId: String?): OperationHandle {
        val op = operations.create("deleteInstance", "instance", instanceId ?: "")
        val id = instanceId ?: return OperationHandle(operations.fail(op.id, "INVALID", "instanceId is null").let { op.id })
        if (instances.delete(id)) operations.complete(op.id, "Instance $id deleted")
        else operations.fail(op.id, "NOT_DELETED", "instance not found or protected")
        stateVersion.incrementAndGet()
        return OperationHandle(op.id)
    }

    override fun startInstance(instanceId: String?): OperationHandle {
        val id = instanceId ?: "default"
        return launch("startInstance", "instance", id) {
            when (id) {
                "default" -> {
                    val installed = rootfs.install(MirrorRegistry.defaultOrder.map { it.alpineBaseUrl })
                    if (installed) {
                        rootfs.ensureRuntimeConfig()
                        pty.rootfsPath = rootfs.path()
                        instances.updateStatus("default", "ready")
                    }
                    "PRoot instance ready"
                }
                "qemu-default" -> {
                    qemuActive = true
                    pty.close()
                    ptyOpen = false
                    qemu.open()
                    instances.updateStatus("qemu-default", "ready")
                    "QEMU instance started"
                }
                else -> throw IllegalStateException("rootfs provisioning for new instances is pending")
            }
        }
    }

    override fun stopInstance(instanceId: String?): OperationHandle {
        val id = instanceId ?: "default"
        return launch("stopInstance", "instance", id) {
            when (id) {
                "default" -> {
                    pty.close(); ptyOpen = false
                    instances.updateStatus("default", "stopped")
                    "PRoot instance stopped"
                }
                "qemu-default" -> {
                    qemu.close(); qemuActive = false
                    instances.updateStatus("qemu-default", "stopped")
                    "QEMU instance stopped"
                }
                else -> {
                    instances.updateStatus(id, "stopped")
                    "Instance $id stopped"
                }
            }
        }
    }

    override fun listSessions(page: PageRequest?): SessionPage = SessionPage(emptyList(), null, 0)

    override fun openSession(request: OpenSessionRequest?): OperationHandle {
        val op = operations.create("openSession", "session", "default")
        qemuActive = false
        val installed = rootfs.install(MirrorRegistry.defaultOrder.map { it.alpineBaseUrl })
        if (installed) {
            rootfs.ensureRuntimeConfig()
            pty.rootfsPath = rootfs.path()
        }
        val ok = pty.open()
        ptyOpen = ok
        instances.updateStatus("default", if (ok) "ready" else "error")
        operations.complete(op.id, if (ok) "PRoot session opened" else "PRoot open failed")
        stateVersion.incrementAndGet()
        return OperationHandle(op.id)
    }

    override fun openQemuSession(instanceId: String?): OperationHandle {
        val op = operations.create("openQemuSession", "session", instanceId ?: "qemu-default")
        qemuActive = true
        pty.close()
        ptyOpen = false
        val ok = qemu.open()
        instances.updateStatus("qemu-default", if (ok) "ready" else "error")
        operations.complete(op.id, if (ok) "QEMU session opened" else "QEMU open failed")
        stateVersion.incrementAndGet()
        return OperationHandle(op.id)
    }

    override fun closeSession(sessionId: String?): OperationHandle {
        val op = operations.create("closeSession", "session", sessionId ?: "")
        pty.close()
        ptyOpen = false
        qemu.close()
        qemuActive = false
        instances.updateStatus("default", "stopped")
        instances.updateStatus("qemu-default", "stopped")
        operations.complete(op.id, "Session closed")
        stateVersion.incrementAndGet()
        return OperationHandle(op.id)
    }

    override fun sendInput(sessionId: String?, request: InputBatch?): OperationResult {
        if (request == null || request.bytes.isEmpty()) return ok()
        val max = buildRuntimeCapabilities().maxInputBatchBytes
        if (request.bytes.size > max) return error("INPUT_TOO_LARGE", "input exceeds $max bytes")
        if (qemuActive) qemu.write(request.bytes) else pty.write(request.bytes)
        return ok()
    }

    override fun resizePty(sessionId: String?, rows: Int, cols: Int): OperationResult {
        if (qemuActive) qemu.resize(cols, rows) else pty.resize(cols, rows)
        return ok()
    }

    override fun migrateSession(sessionId: String?, targetInstanceId: String?, preference: String?): OperationHandle {
        val op = operations.create("migrateSession", "session", sessionId ?: "")
        executor.execute {
            operations.fail(op.id, "MIGRATION_EXECUTOR_PENDING", "Session migration planner is implemented; filesystem/session transfer executor is pending")
            stateVersion.incrementAndGet()
        }
        return OperationHandle(op.id)
    }

    override fun installAgentPackage(packageId: String?, version: String?, runtimeType: String?): OperationHandle {
        val id = packageId ?: ""
        return launch("installAgentPackage", "package", id) {
            val rt = parseRuntimeType(runtimeType)
            packages.install(rt, id, version).getOrThrow()
        }
    }

    override fun applyConfigProjection(instanceId: String?, agentId: String?): OperationHandle {
        val id = instanceId ?: "default"
        val agent = agentId ?: ""
        return launch("applyConfigProjection", "instance", id) {
            val inst = instances.get(id)
            val targetRoot = when {
                inst != null && inst.runtimeType == RuntimeType.QEMU_TCG ->
                    throw IllegalStateException("QEMU rootfs is not directly mounted; config projection is wired for PRoot instances")
                inst != null -> inst.rootfsPath
                else -> rootfs.path()
            }
            val written = configProjection.apply(targetRoot, id, agent, RuntimeType.PROOT, inst?.distro ?: "Alpine")
            "projected ${written.size} files: ${written.joinToString(",")}"
        }
    }

    override fun provisionSsh(instanceId: String?, runtimeType: String?): OperationHandle {
        val id = instanceId ?: "default"
        return launch("provisionSsh", "ssh", id) {
            val plan = sshRoutes.provision(id, parseRuntimeType(runtimeType))
            val args = plan.hostForwardArguments.joinToString(" ")
            "route ${plan.route.address}:${plan.route.hostPort} guestPort=${plan.sshdListenPort} $args".trim()
        }
    }

    override fun getRuntimeOverview(): String {
        val root = JSONObject()
        val instArray = JSONArray()
        instances.list().forEach { inst ->
            instArray.put(JSONObject().apply {
                put("id", inst.id)
                put("name", inst.name)
                put("distro", inst.distro)
                put("runtimeType", inst.runtimeType.name)
                put("status", inst.status)
                put("rootfsPath", inst.rootfsPath)
            })
        }
        root.put("instances", instArray)
        root.put("packages", JSONArray(packages.statusJson()))
        root.put("sshRoutes", JSONArray(sshRoutes.statusJson()))
        root.put("snapshots", JSONArray(snapshots.listJson()))
        root.put("operations", operations.count())
        resourceMonitor.latest(if (qemuActive) "qemu-default" else "default")?.let { sample ->
            root.put("resources", JSONObject().apply {
                put("instanceId", sample.instanceId)
                put("runtimeType", sample.runtimeType.name)
                put("cpuPercent", sample.cpuPercent)
                put("memoryUsedMb", sample.memoryUsedMb)
                put("memoryTotalMb", sample.memoryTotalMb)
                put("diskUsedMb", sample.diskUsedMb)
                put("diskTotalMb", sample.diskTotalMb)
                put("processCount", sample.processCount)
                put("timestampMs", sample.timestampMs)
            })
        }
        root.put("qemuActive", qemuActive)
        root.put("stateVersion", stateVersion.get())
        return root.toString()
    }

    override fun createSnapshot(request: CreateSnapshotRequest?): OperationHandle {
        val type = request?.type ?: "qemu-disk"
        val targetId = request?.targetId ?: "qemu-default"
        return launch("createSnapshot", "snapshot", targetId) {
            val dto = snapshots.create(
                type = type,
                targetId = targetId,
                credentialPolicy = request?.credentialPolicy ?: "mask",
                qemuRunning = qemuActive,
            ).getOrThrow()
            "${dto.id} ${dto.path}"
        }
    }

    override fun restoreSnapshot(snapshotId: String?): OperationHandle {
        val id = snapshotId ?: ""
        return launch("restoreSnapshot", "snapshot", id) {
            snapshots.restore(id, qemuActive).getOrThrow()
        }
    }

    override fun submitCredential(request: CredentialSubmitRequest?): OperationHandle = stubOperation()
    override fun listCredentialRefs(page: PageRequest?): CredentialRefPage = CredentialRefPage(emptyList(), null, 0)
    override fun deleteCredentialRef(credentialRefId: String?): OperationResult = ok()

    override fun getOperation(operationId: String?): OperationDto = operations.get(operationId)

    override fun listOperations(page: PageRequest?): OperationPage = operations.list()

    override fun cancelOperation(operationId: String?): OperationResult = ok()

    override fun requestOutputReplay(clientToken: String?, sessionId: String?, fromSequence: Long): OperationResult {
        pty.replay(fromSequence)
        return ok()
    }

    override fun ackOutput(clientToken: String?, sessionId: String?, upToSequence: Long): OperationResult = ok()

    override fun registerCallback(clientToken: String?, callback: IRuntimeCallback?) {
        if (clientToken != null && callback != null) {
            pty.register(clientToken, callback)
            qemu.register(clientToken, callback)
        }
    }

    override fun unregisterCallback(clientToken: String?) {
        if (clientToken != null) {
            pty.unregister(clientToken)
            qemu.unregister(clientToken)
        }
    }

    fun close() {
        pty.close()
        qemu.close()
        executor.shutdownNow()
    }

    private fun parseRuntimeType(value: String?): RuntimeType = when (value?.uppercase()) {
        "QEMU", "QEMU_TCG" -> RuntimeType.QEMU_TCG
        else -> RuntimeType.PROOT
    }

    private fun launch(type: String, targetType: String, targetId: String, block: () -> String): OperationHandle {
        val op = operations.create(type, targetType, targetId)
        executor.execute {
            runCatching { block() }
                .onSuccess { result -> operations.complete(op.id, "Completed", result) }
                .onFailure { error -> operations.fail(op.id, "FAILED", error.message ?: error.javaClass.simpleName) }
            stateVersion.incrementAndGet()
        }
        return OperationHandle(op.id)
    }

    private fun ok() = OperationResult(true, "OK", "ok", "")
    private fun error(code: String, message: String) = OperationResult(false, code, message, "")
    private fun stubOperation(): OperationHandle {
        val op = operations.create("stub", "system", "stub")
        operations.complete(op.id, "Stub operation")
        return OperationHandle(op.id)
    }
}
