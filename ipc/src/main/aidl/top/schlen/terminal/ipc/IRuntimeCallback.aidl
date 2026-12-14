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


interface IRuntimeCallback {
    void onInstanceChanged(in InstanceDto instance);
    void onSessionChanged(in SessionDto session);
    void onOperationChanged(in OperationDto operation);
    void onOutputBatch(in OutputBatchDto batch);
    void onOutputGap(in OutputGapDto gap);
    void onCapabilitiesChanged(in RuntimeCapabilities capabilities);
    void onError(in RuntimeErrorDto error);
}
