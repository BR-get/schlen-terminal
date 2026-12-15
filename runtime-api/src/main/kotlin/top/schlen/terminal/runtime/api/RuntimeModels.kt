package top.schlen.terminal.runtime.api

enum class RuntimeType { PROOT, QEMU_TCG }

enum class RuntimeLifecycle {
    SPEC_CREATED,
    PREPARING,
    READY,
    STARTING,
    RUNNING,
    PAUSED,
    STOPPING,
    STOPPED,
    ERROR,
    INTERRUPTED,
}

enum class Architecture { AARCH64, ARMV7, X86_64, I386, RISCV64, OTHER }

enum class NetworkMode { HOST_STACK, QEMU_USER_NAT, DISABLED }

enum class FileShareMode { BIND, VIRTFS_9P, IMAGE_ONLY, DISABLED }

data class RuntimeCapabilities(
    val guestKernel: Boolean,
    val rootless: Boolean,
    val architectureEmulation: Boolean,
    val fileBind: Boolean,
    val userNetworking: Boolean,
    val hostNetworkBridge: Boolean,
    val suspendResume: Boolean,
    val poweredOffSnapshot: Boolean,
    val maxVcpu: Int,
) {
    companion object {
        val PROOT = RuntimeCapabilities(
            guestKernel = false,
            rootless = true,
            architectureEmulation = false,
            fileBind = true,
            userNetworking = true,
            hostNetworkBridge = true,
            suspendResume = false,
            poweredOffSnapshot = true,
            maxVcpu = 0,
        )

        val QEMU_TCG = RuntimeCapabilities(
            guestKernel = true,
            rootless = true,
            architectureEmulation = true,
            fileBind = false,
            userNetworking = true,
            hostNetworkBridge = false,
            suspendResume = true,
            poweredOffSnapshot = true,
            maxVcpu = 8,
        )
    }
}

data class ResourceLimits(
    val vcpus: Int,
    val memoryMb: Int,
    val diskGb: Int,
) {
    companion object {
        val QEMU_DEFAULT = ResourceLimits(vcpus = 2, memoryMb = 1536, diskGb = 16)
    }
}

data class RuntimeConfig(
    val runtimeType: RuntimeType,
    val distribution: String,
    val architecture: Architecture,
    val resources: ResourceLimits = ResourceLimits(0, 0, 0),
    val networkMode: NetworkMode = NetworkMode.HOST_STACK,
    val fileShareMode: FileShareMode = FileShareMode.BIND,
    val sourceRef: String? = null,
    val extra: Map<String, String> = emptyMap(),
)

data class RuntimeStatus(
    val instanceId: String,
    val lifecycle: RuntimeLifecycle,
    val capabilities: RuntimeCapabilities,
    val detail: String,
    val mtTCG: String? = null,
)

data class ResourceUsage(
    val instanceId: String,
    val cpuPercent: Double,
    val memoryMb: Long,
    val diskUsedMb: Long,
    val processCount: Int,
    val timestampMs: Long,
)

data class InstanceSpec(
    val id: String,
    val name: String,
    val config: RuntimeConfig,
    val rootfsRef: String? = null,
    val diskRef: String? = null,
    val kernelRef: String? = null,
    val initrdRef: String? = null,
)

data class PtyEndpoint(
    val instanceId: String,
    val sessionId: String,
    val rows: Int,
    val columns: Int,
)

data class NetworkEndpoint(
    val instanceId: String,
    val mode: NetworkMode,
    val address: String,
    val hostPort: Int?,
    val guestPort: Int?,
)

data class FileShareEndpoint(
    val instanceId: String,
    val mode: FileShareMode,
    val hostPath: String,
    val guestMount: String,
    val readOnly: Boolean,
)

interface RuntimeEngine {
    val type: RuntimeType
    fun capabilities(): RuntimeCapabilities
    fun prepare(spec: InstanceSpec): Result<RuntimeStatus>
    fun start(spec: InstanceSpec): Result<RuntimeStatus>
    fun stop(instanceId: String): Result<RuntimeStatus>
    fun pause(instanceId: String): Result<RuntimeStatus> = Result.failure(UnsupportedOperationException())
    fun resume(instanceId: String): Result<RuntimeStatus> = Result.failure(UnsupportedOperationException())
    fun status(instanceId: String): RuntimeStatus
    fun resources(instanceId: String): ResourceUsage?
}
