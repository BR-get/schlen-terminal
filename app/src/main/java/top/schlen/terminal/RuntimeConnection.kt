// SPDX-FileCopyrightText: 2026 Shundebo
// SPDX-License-Identifier: Apache-2.0

package top.schlen.terminal

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import android.os.RemoteException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import top.schlen.terminal.ipc.IRuntimeCallback
import top.schlen.terminal.ipc.IRuntimeService
import android.os.ParcelFileDescriptor
import top.schlen.terminal.ipc.CreateInstanceRequest
import top.schlen.terminal.ipc.CreateSnapshotRequest
import top.schlen.terminal.ipc.CredentialRefDto
import top.schlen.terminal.ipc.CredentialSubmitRequest
import top.schlen.terminal.ipc.InputBatch
import top.schlen.terminal.ipc.InstanceDto
import top.schlen.terminal.ipc.OperationDto
import top.schlen.terminal.ipc.OperationHandle
import top.schlen.terminal.ipc.SessionDto
import top.schlen.terminal.ipc.OperationResult
import top.schlen.terminal.ipc.OutputBatchDto
import top.schlen.terminal.ipc.OutputGapDto
import top.schlen.terminal.ipc.RuntimeCapabilities
import top.schlen.terminal.ipc.RuntimeErrorDto
import top.schlen.terminal.ipc.RuntimeSnapshotMeta

sealed interface RuntimeConnectionState {
    data object Disconnected : RuntimeConnectionState
    data object Connecting : RuntimeConnectionState
    data object Connected : RuntimeConnectionState
    data class Error(val message: String) : RuntimeConnectionState
}

class RuntimeConnection private constructor(private val context: Context) {
    private val _state = MutableStateFlow<RuntimeConnectionState>(RuntimeConnectionState.Disconnected)
    val state: StateFlow<RuntimeConnectionState> = _state

    private val _snapshot = MutableStateFlow<RuntimeSnapshotMeta?>(null)
    val snapshot: StateFlow<RuntimeSnapshotMeta?> = _snapshot

    @Volatile
    private var service: IRuntimeService? = null

    private var sessionHandle: String? = null
    private val clientToken = "main-${System.currentTimeMillis()}"
    private val outputListeners = mutableListOf<(OutputBatchDto) -> Unit>()

    private val runtimeCallback = object : IRuntimeCallback.Stub() {
        override fun onInstanceChanged(instance: InstanceDto?) = Unit
        override fun onSessionChanged(session: SessionDto?) = Unit
        override fun onOperationChanged(operation: OperationDto?) = Unit
        override fun onOutputBatch(batch: OutputBatchDto?) {
            if (batch == null) return
            outputListeners.toList().forEach { it(batch) }
        }
        override fun onOutputGap(gap: OutputGapDto?) = Unit
        override fun onCapabilitiesChanged(capabilities: RuntimeCapabilities?) = Unit
        override fun onError(error: RuntimeErrorDto?) = Unit
    }

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = binder?.let { IRuntimeService.Stub.asInterface(it) }
            _state.value = if (service != null) RuntimeConnectionState.Connected else RuntimeConnectionState.Error("Binder unavailable")
            runCatching { service?.registerCallback(clientToken, runtimeCallback) }
            refresh()
            startPty()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            _state.value = RuntimeConnectionState.Disconnected
        }

        override fun onBindingDied(name: ComponentName?) {
            service = null
            _state.value = RuntimeConnectionState.Error("Binding died")
        }
    }

    fun bind() {
        if (service != null) return
        _state.value = RuntimeConnectionState.Connecting
        val intent = Intent(context, Class.forName("top.schlen.terminal.runtime.RuntimeService"))
        context.startForegroundService(intent)
        context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
    }

    fun unbind() {
        runCatching { service?.unregisterCallback(clientToken) }
        service = null
        runCatching { context.unbindService(connection) }
        _state.value = RuntimeConnectionState.Disconnected
    }

    fun addOutputListener(listener: (OutputBatchDto) -> Unit) {
        outputListeners.add(listener)
    }

    fun removeOutputListener(listener: (OutputBatchDto) -> Unit) {
        outputListeners.remove(listener)
    }

    fun startPty(): OperationResult? = runCatching {
        val result = service?.openSession(null)
        sessionHandle = result?.operationId
        OperationResult(true, "OK", "session requested", sessionHandle ?: "")
    }.getOrNull()

    fun startQemu(): OperationResult? = runCatching {
        val result = service?.openQemuSession("qemu-default")
        sessionHandle = result?.operationId
        OperationResult(true, "OK", "qemu session requested", sessionHandle ?: "")
    }.getOrNull()

    fun sendPtyInput(bytes: ByteArray): OperationResult? = runCatching {
        service?.sendInput(sessionHandle ?: "pty-main", InputBatch("pty-main", bytes, 0))
    }.getOrNull()

    fun resizePty(columns: Int, rows: Int): OperationResult? = runCatching {
        service?.resizePty(sessionHandle ?: "pty-main", rows, columns)
    }.getOrNull()

    fun refresh() {
        val current = service
        if (current == null) {
            _state.value = RuntimeConnectionState.Error("Runtime not connected")
            return
        }
        try {
            _snapshot.value = current.syncRuntimeState(_snapshot.value?.stateVersion ?: -1L)
            _state.value = RuntimeConnectionState.Connected
        } catch (e: RemoteException) {
            service = null
            _state.value = RuntimeConnectionState.Error(e.message ?: "IPC failed")
        }
    }

    fun closeSession(): OperationHandle? = runCatching { service?.closeSession(sessionHandle) }.getOrNull()

    fun fetchOverview(): String =
        runCatching { service?.getRuntimeOverview() }.getOrNull() ?: "{}"

    fun installAgentPackage(packageId: String, version: String = "", runtimeType: String = "PROOT"): OperationHandle? =
        runCatching { service?.installAgentPackage(packageId, version, runtimeType) }.getOrNull()

    fun applyConfigProjection(instanceId: String = "default", agentId: String): OperationHandle? =
        runCatching { service?.applyConfigProjection(instanceId, agentId) }.getOrNull()

    fun provisionSsh(instanceId: String = "default", runtimeType: String = "PROOT"): OperationHandle? =
        runCatching { service?.provisionSsh(instanceId, runtimeType) }.getOrNull()

    fun createInstance(name: String, distro: String = "Alpine", envRef: String = "proot-alpine"): OperationHandle? =
        runCatching {
            service?.createInstance(CreateInstanceRequest(name, distro, envRef, "ui-${System.currentTimeMillis()}"))
        }.getOrNull()

    fun deleteInstance(instanceId: String): OperationHandle? =
        runCatching { service?.deleteInstance(instanceId) }.getOrNull()

    fun startInstance(instanceId: String): OperationHandle? =
        runCatching { service?.startInstance(instanceId) }.getOrNull()

    fun stopInstance(instanceId: String): OperationHandle? =
        runCatching { service?.stopInstance(instanceId) }.getOrNull()

    fun createSnapshot(type: String = "qemu-disk", targetId: String = "qemu-default", credentialPolicy: String = "mask"): OperationHandle? =
        runCatching {
            service?.createSnapshot(CreateSnapshotRequest(type, targetId, "internal", credentialPolicy, "ui-${System.currentTimeMillis()}", "{}"))
        }.getOrNull()

    fun restoreSnapshot(snapshotId: String): OperationHandle? =
        runCatching { service?.restoreSnapshot(snapshotId) }.getOrNull()

    fun migrateSession(sessionId: String, targetInstanceId: String, preference: String = "AUTO"): OperationHandle? =
        runCatching { service?.migrateSession(sessionId, targetInstanceId, preference) }.getOrNull()

    fun submitCredential(label: String, kind: String, plaintext: String): OperationHandle? {
        val file = java.io.File(context.cacheDir, "credential-submit.tmp")
        return runCatching {
            file.writeText(plaintext)
            file.setReadable(true, true)
            file.setWritable(true, true)
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            try {
                service?.submitCredential(CredentialSubmitRequest(label, kind, pfd, 0L))
            } finally {
                runCatching { pfd.close() }
                runCatching { file.delete() }
            }
        }.getOrNull()
    }

    fun listCredentialRefs(): List<CredentialRefDto> =
        runCatching { service?.listCredentialRefs(null)?.items ?: emptyList() }.getOrDefault(emptyList())

    fun deleteCredentialRef(refId: String): OperationResult? =
        runCatching { service?.deleteCredentialRef(refId) }.getOrNull()

    fun configureProviderEnv(instanceId: String, engineId: String, provider: String): OperationHandle? =
        runCatching { service?.configureProviderEnv(instanceId, engineId, provider) }.getOrNull()

    fun launchEngine(instanceId: String, engineId: String, provider: String): OperationHandle? =
        runCatching { service?.launchEngine(instanceId, engineId, provider) }.getOrNull()

    fun createAgentSession(name: String, engineId: String, instanceId: String): OperationHandle? =
        runCatching { service?.createAgentSession(name, engineId, instanceId) }.getOrNull()

    fun ensureAssetGroup(groupId: String): OperationHandle? =
        runCatching { service?.ensureAssetGroup(groupId) }.getOrNull()

    fun refreshAssetManifest(): OperationHandle? =
        runCatching { service?.refreshAssetManifest() }.getOrNull()

    fun clearAssetCache(groupId: String): OperationHandle? =
        runCatching { service?.clearAssetCache(groupId) }.getOrNull()

    fun prepareWindowsRuntime(): OperationHandle? =
        runCatching { service?.prepareWindowsRuntime() }.getOrNull()

    fun openWindowsConsole(guestExecutable: String): OperationHandle? =
        runCatching { service?.openWindowsConsole(guestExecutable) }.getOrNull()

    fun startPlugin(pluginId: String): OperationHandle? =
        runCatching { service?.startPlugin(pluginId) }.getOrNull()

    fun stopPlugin(pluginId: String): OperationHandle? =
        runCatching { service?.stopPlugin(pluginId) }.getOrNull()

    fun deleteSnapshot(snapshotId: String): OperationHandle? =
        runCatching { service?.deleteSnapshot(snapshotId) }.getOrNull()

    fun operationText(operationId: String?): String {
        if (operationId.isNullOrBlank()) return ""
        val op = runCatching { service?.getOperation(operationId) }.getOrNull() ?: return ""
        val extra = op.errorMessage ?: op.resultRef ?: ""
        return "${op.id}: ${op.status} · ${op.progressLabel}${if (extra.isNotBlank()) " · $extra" else ""}"
    }

    companion object {
        @Volatile
        private var instance: RuntimeConnection? = null

        fun get(context: Context): RuntimeConnection {
            val appContext = context.applicationContext
            return instance ?: synchronized(this) {
                instance ?: RuntimeConnection(appContext).also { instance = it }
            }
        }
    }
}

