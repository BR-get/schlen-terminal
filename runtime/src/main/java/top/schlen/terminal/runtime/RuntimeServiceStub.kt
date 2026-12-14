package top.schlen.terminal.runtime

import top.schlen.terminal.ipc.*

class RuntimeServiceStub : IRuntimeService.Stub() {
    private var stateVersion = 0L

    override fun getProtocolVersion(): ProtocolVersion = buildProtocolVersion()

    override fun getRuntimeCapabilities(): RuntimeCapabilities = buildRuntimeCapabilities()

    override fun syncRuntimeState(version: Long): RuntimeSnapshotMeta {
        if (version != stateVersion) stateVersion += 1
        return RuntimeSnapshotMeta(stateVersion, 0, 0, 0, 0, buildProtocolVersion(), buildRuntimeCapabilities())
    }

    private fun buildProtocolVersion() = ProtocolVersion(1, 0, 0, 1, android.os.Bundle())

    private fun buildRuntimeCapabilities() = RuntimeCapabilities(
        android.os.Bundle(),
        listOf("open-shell"),
        emptyList<String>(),
        64 * 1024,
        64 * 1024,
        false,
        false,
    )

    override fun listInstances(page: PageRequest?): InstancePage = InstancePage(emptyList(), null, 0)
    override fun createInstance(request: CreateInstanceRequest?): OperationHandle = stubOperation()
    override fun deleteInstance(instanceId: String?): OperationHandle = stubOperation()
    override fun startInstance(instanceId: String?): OperationHandle = stubOperation()
    override fun stopInstance(instanceId: String?): OperationHandle = stubOperation()
    override fun listSessions(page: PageRequest?): SessionPage = SessionPage(emptyList(), null, 0)
    override fun openSession(request: OpenSessionRequest?): OperationHandle = stubOperation()
    override fun closeSession(sessionId: String?): OperationHandle = stubOperation()
    override fun sendInput(sessionId: String?, request: InputBatch?): OperationResult = ok()
    override fun resizePty(sessionId: String?, rows: Int, cols: Int): OperationResult = ok()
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
    override fun requestOutputReplay(clientToken: String?, sessionId: String?, fromSequence: Long): OperationResult = ok()
    override fun ackOutput(clientToken: String?, sessionId: String?, upToSequence: Long): OperationResult = ok()
    override fun registerCallback(clientToken: String?, callback: IRuntimeCallback?) = Unit
    override fun unregisterCallback(clientToken: String?) = Unit

    fun close() = Unit

    private fun ok() = OperationResult(true, "OK", "stub", "")
    private fun stubOperation() = OperationHandle("stub-operation")
}
