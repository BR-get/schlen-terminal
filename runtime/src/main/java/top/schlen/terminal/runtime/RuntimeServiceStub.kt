package top.schlen.terminal.runtime

import top.schlen.terminal.ipc.*

class RuntimeServiceStub(private val application: android.app.Application) : IRuntimeService.Stub() {
    private var stateVersion = 0L
    private val pty = PtySessionManager()
    private val rootfs = AlpineRootfsManager(application)

    init {
        pty.nativeLibraryDir = application.applicationInfo.nativeLibraryDir
        pty.rootfsPath = if (rootfs.isInstalled()) rootfs.path() else null
    }

    override fun getProtocolVersion(): ProtocolVersion = buildProtocolVersion()

    override fun getRuntimeCapabilities(): RuntimeCapabilities = buildRuntimeCapabilities()

    override fun syncRuntimeState(version: Long): RuntimeSnapshotMeta {
        if (version != stateVersion) stateVersion += 1
        return RuntimeSnapshotMeta(stateVersion, 0, 1, 0, 0, buildProtocolVersion(), buildRuntimeCapabilities())
    }

    private fun buildProtocolVersion() = ProtocolVersion(1, 0, 0, 1, android.os.Bundle())

    private fun buildRuntimeCapabilities() = RuntimeCapabilities(
        android.os.Bundle(),
        listOf("open-shell", "system-pty"),
        emptyList<String>(),
        64 * 1024,
        64 * 1024,
        false,
        false,
    )

    override fun listInstances(page: PageRequest?): InstancePage = InstancePage(emptyList(), null, 0)
    override fun createInstance(request: CreateInstanceRequest?): OperationHandle = stubOperation()
    override fun deleteInstance(instanceId: String?): OperationHandle = stubOperation()
    override fun startInstance(instanceId: String?): OperationHandle {
        val installed = rootfs.install(MirrorRegistry.defaultOrder.map { it.alpineBaseUrl })
        if (installed) {
            pty.rootfsPath = rootfs.path()
        }
        return stubOperation()
    }
    override fun stopInstance(instanceId: String?): OperationHandle = stubOperation()

    override fun listSessions(page: PageRequest?): SessionPage = SessionPage(emptyList(), null, 0)
    override fun openSession(request: OpenSessionRequest?): OperationHandle {
        val installed = rootfs.install(MirrorRegistry.defaultOrder.map { it.alpineBaseUrl })
        if (installed) pty.rootfsPath = rootfs.path()
        pty.open()
        return stubOperation()
    }
    override fun closeSession(sessionId: String?): OperationHandle {
        pty.close()
        return stubOperation()
    }
    override fun sendInput(sessionId: String?, request: InputBatch?): OperationResult {
        if (request == null || request.bytes.isEmpty()) return ok()
        val max = buildRuntimeCapabilities().maxInputBatchBytes
        if (request.bytes.size > max) return error("INPUT_TOO_LARGE", "input exceeds $max bytes")
        pty.write(request.bytes)
        return ok()
    }
    override fun resizePty(sessionId: String?, rows: Int, cols: Int): OperationResult {
        pty.resize(cols, rows)
        return ok()
    }
    override fun migrateSession(sessionId: String?, targetInstanceId: String?, preference: String?): OperationHandle = stubOperation()

    override fun createSnapshot(request: CreateSnapshotRequest?): OperationHandle = stubOperation()
    override fun restoreSnapshot(snapshotId: String?): OperationHandle = stubOperation()

    override fun submitCredential(request: CredentialSubmitRequest?): OperationHandle = stubOperation()
    override fun listCredentialRefs(page: PageRequest?): CredentialRefPage = CredentialRefPage(emptyList(), null, 0)
    override fun deleteCredentialRef(credentialRefId: String?): OperationResult = ok()

    override fun getOperation(operationId: String?): OperationDto = OperationDto(
        operationId ?: "", "", "", "", "completed", 100, "Stub", 0L, 0L, 0L, 0L,
        "stub", "", false, null, null, null, null, 1,
    )
    override fun listOperations(page: PageRequest?): OperationPage = OperationPage(emptyList(), null, 0)
    override fun cancelOperation(operationId: String?): OperationResult = ok()

    override fun requestOutputReplay(clientToken: String?, sessionId: String?, fromSequence: Long): OperationResult {
        pty.replay(fromSequence)
        return ok()
    }
    override fun ackOutput(clientToken: String?, sessionId: String?, upToSequence: Long): OperationResult = ok()

    override fun registerCallback(clientToken: String?, callback: IRuntimeCallback?) {
        if (clientToken != null && callback != null) pty.register(clientToken, callback)
    }
    override fun unregisterCallback(clientToken: String?) {
        if (clientToken != null) pty.unregister(clientToken)
    }

    fun close() {
        pty.close()
    }

    private fun ok() = OperationResult(true, "OK", "stub", "")
    private fun error(code: String, message: String) = OperationResult(false, code, message, "")
    private fun stubOperation() = OperationHandle("stub-operation")
}
