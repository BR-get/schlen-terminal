package top.schlen.terminal.ipc;
import top.schlen.terminal.ipc.ProtocolVersion;
import top.schlen.terminal.ipc.RuntimeCapabilities;
import top.schlen.terminal.ipc.RuntimeSnapshotMeta;
import top.schlen.terminal.ipc.PageRequest;
import top.schlen.terminal.ipc.InstanceDto;
import top.schlen.terminal.ipc.SessionDto;
import top.schlen.terminal.ipc.OperationDto;
import top.schlen.terminal.ipc.SnapshotDto;
import top.schlen.terminal.ipc.EngineDto;
import top.schlen.terminal.ipc.ProviderProfileDto;
import top.schlen.terminal.ipc.PluginDto;
import top.schlen.terminal.ipc.CredentialRefDto;
import top.schlen.terminal.ipc.OperationHandle;
import top.schlen.terminal.ipc.OperationResult;
import top.schlen.terminal.ipc.CreateInstanceRequest;
import top.schlen.terminal.ipc.OpenSessionRequest;
import top.schlen.terminal.ipc.InputBatch;
import top.schlen.terminal.ipc.CreateSnapshotRequest;
import top.schlen.terminal.ipc.CredentialSubmitRequest;
import top.schlen.terminal.ipc.OutputBatchDto;
import top.schlen.terminal.ipc.OutputGapDto;
import top.schlen.terminal.ipc.RuntimeErrorDto;
import top.schlen.terminal.ipc.InstancePage;
import top.schlen.terminal.ipc.SessionPage;
import top.schlen.terminal.ipc.OperationPage;
import top.schlen.terminal.ipc.CredentialRefPage;
import top.schlen.terminal.ipc.IRuntimeCallback;


interface IRuntimeService {
    ProtocolVersion getProtocolVersion();
    RuntimeCapabilities getRuntimeCapabilities();
    RuntimeSnapshotMeta syncRuntimeState(long version);

    InstancePage listInstances(in PageRequest page);
    OperationHandle createInstance(in CreateInstanceRequest request);
    OperationHandle deleteInstance(String instanceId);
    OperationHandle startInstance(String instanceId);
    OperationHandle stopInstance(String instanceId);

    SessionPage listSessions(in PageRequest page);
    OperationHandle openSession(in OpenSessionRequest request);
    OperationHandle openQemuSession(String instanceId);
    OperationHandle closeSession(String sessionId);
    OperationResult sendInput(String sessionId, in InputBatch request);
    OperationResult resizePty(String sessionId, int rows, int cols);
    OperationHandle migrateSession(String sessionId, String targetInstanceId, String preference);

    OperationHandle installAgentPackage(String packageId, String version, String runtimeType);
    OperationHandle applyConfigProjection(String instanceId, String agentId);
    OperationHandle provisionSsh(String instanceId, String runtimeType);
    OperationHandle configureProviderEnv(String instanceId, String engineId, String provider);
    OperationHandle launchEngine(String instanceId, String engineId, String provider);
    OperationHandle createAgentSession(String name, String engineId, String instanceId);
    String getRuntimeOverview();

    OperationHandle createSnapshot(in CreateSnapshotRequest request);
    OperationHandle restoreSnapshot(String snapshotId);
    OperationHandle deleteSnapshot(String snapshotId);

    OperationHandle submitCredential(in CredentialSubmitRequest request);
    CredentialRefPage listCredentialRefs(in PageRequest page);
    OperationResult deleteCredentialRef(String credentialRefId);

    OperationDto getOperation(String operationId);
    OperationPage listOperations(in PageRequest page);
    OperationResult cancelOperation(String operationId);

    OperationResult requestOutputReplay(String clientToken, String sessionId, long fromSequence);
    OperationResult ackOutput(String clientToken, String sessionId, long upToSequence);

    void registerCallback(String clientToken, IRuntimeCallback callback);
    void unregisterCallback(String clientToken);
}
