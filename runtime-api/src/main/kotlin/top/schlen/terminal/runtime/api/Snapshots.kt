package top.schlen.terminal.runtime.api

enum class SnapshotScope { INSTANCE, GLOBAL_CONFIG, SESSION }

enum class SnapshotState { PLANNED, RUNNING, COMPLETED, FAILED, RESTORING, RESTORED }

data class SnapshotFileEntry(
    val relativePath: String,
    val sha256: String,
    val sizeBytes: Long,
    val redacted: Boolean = false,
)

data class SnapshotManifest(
    val schemaVersion: Int = 1,
    val id: String,
    val scope: SnapshotScope,
    val targetId: String?,
    val createdAtMs: Long,
    val runtimeType: RuntimeType? = null,
    val packageRefs: List<String> = emptyList(),
    val files: List<SnapshotFileEntry> = emptyList(),
    val credentialPolicy: String = CredentialMaskPolicy.MASK,
    val state: SnapshotState = SnapshotState.PLANNED,
)

data class SnapshotRequest(
    val id: String,
    val scope: SnapshotScope,
    val targetId: String?,
    val runtimeType: RuntimeType?,
    val instanceRunning: Boolean,
    val allowRunningCapture: Boolean = false,
    val files: List<SnapshotFileEntry>,
    val packageRefs: List<String> = emptyList(),
    val credentialPolicy: String = CredentialMaskPolicy.MASK,
    val createdAtMs: Long = System.currentTimeMillis(),
)

data class SnapshotPlan(
    val manifest: SnapshotManifest,
    val blockers: List<String>,
    val steps: List<String>,
) {
    val allowed: Boolean get() = blockers.isEmpty()
}

object CredentialMaskPolicy {
    const val MASK = "mask"
    const val ENCRYPT = "encrypt"
    private val sensitiveSegments = setOf(
        "auth.json", "credentials", "credential", "accounts", "account",
        "tokens", "token", "provider-keys", "secrets", "secret",
    )

    fun isSensitive(relativePath: String): Boolean {
        val segments = relativePath.lowercase().split('/').filter { it.isNotBlank() }
        return segments.any { segment ->
            segment in sensitiveSegments ||
                segment.startsWith("auth.") ||
                segment.endsWith(".key") ||
                segment.contains("credential") ||
                segment.contains("secret")
        }
    }

    fun isSupportedExportPolicy(policy: String): Boolean = policy == MASK || policy == ENCRYPT

    fun maskContent(): String = "***REDACTED***\n"
}

object SnapshotPlanner {
    private val sha256Pattern = Regex("^[0-9a-f]{64}$")

    fun plan(request: SnapshotRequest): SnapshotPlan {
        val blockers = mutableListOf<String>()
        if (request.id.isBlank()) blockers += "snapshot id is blank"
        if (request.scope == SnapshotScope.INSTANCE && request.instanceRunning && !request.allowRunningCapture) {
            blockers += "instance must be powered off before instance snapshot"
        }
        if (!CredentialMaskPolicy.isSupportedExportPolicy(request.credentialPolicy)) {
            blockers += "unsupported credential policy: ${request.credentialPolicy}"
        }
        if (request.files.isEmpty()) blockers += "snapshot has no files"
        val seen = hashSetOf<String>()
        request.files.forEach { entry ->
            if (!isSafeRelativePath(entry.relativePath)) blockers += "unsafe path: ${entry.relativePath}"
            if (!seen.add(entry.relativePath)) blockers += "duplicate path: ${entry.relativePath}"
            if (!sha256Pattern.matches(entry.sha256.lowercase())) blockers += "invalid sha256: ${entry.relativePath}"
            if (entry.sizeBytes < 0) blockers += "negative size: ${entry.relativePath}"
            if (CredentialMaskPolicy.isSensitive(entry.relativePath) && !entry.redacted &&
                request.credentialPolicy == CredentialMaskPolicy.MASK
            ) {
                blockers += "sensitive file must be redacted: ${entry.relativePath}"
            }
        }
        val normalizedFiles = request.files.map { entry ->
            if (CredentialMaskPolicy.isSensitive(entry.relativePath) &&
                request.credentialPolicy == CredentialMaskPolicy.MASK
            ) {
                entry.copy(redacted = true)
            } else {
                entry
            }
        }
        val manifest = SnapshotManifest(
            id = request.id,
            scope = request.scope,
            targetId = request.targetId,
            createdAtMs = request.createdAtMs,
            runtimeType = request.runtimeType,
            packageRefs = request.packageRefs,
            files = normalizedFiles,
            credentialPolicy = request.credentialPolicy,
        )
        val steps = listOf(
            "verify instance stopped or snapshot-consistent",
            "collect and hash files",
            "apply credential policy: ${request.credentialPolicy}",
            "write manifest and checksums",
            "mark snapshot completed",
        )
        return SnapshotPlan(manifest = manifest, blockers = blockers, steps = steps)
    }

    fun validateRestore(
        manifest: SnapshotManifest,
        targetRuntimeType: RuntimeType?,
        targetPackages: Set<String>,
    ): List<String> {
        val blockers = mutableListOf<String>()
        if (manifest.schemaVersion != 1) blockers += "unsupported schemaVersion: ${manifest.schemaVersion}"
        if (manifest.id.isBlank()) blockers += "snapshot id is blank"
        if (!CredentialMaskPolicy.isSupportedExportPolicy(manifest.credentialPolicy)) {
            blockers += "unsupported credential policy: ${manifest.credentialPolicy}"
        }
        if (manifest.files.isEmpty()) blockers += "snapshot has no files"
        val seen = hashSetOf<String>()
        manifest.files.forEach { entry ->
            if (!isSafeRelativePath(entry.relativePath)) blockers += "unsafe path: ${entry.relativePath}"
            if (!seen.add(entry.relativePath)) blockers += "duplicate path: ${entry.relativePath}"
            if (!sha256Pattern.matches(entry.sha256.lowercase())) blockers += "invalid sha256: ${entry.relativePath}"
        }
        val missingPackages = manifest.packageRefs.filter { it !in targetPackages }
        if (missingPackages.isNotEmpty()) blockers += "missing packages: ${missingPackages.joinToString(",")}"
        if (manifest.runtimeType != null && targetRuntimeType != null && manifest.runtimeType != targetRuntimeType) {
            // Cross-runtime restore is allowed only when the shared package set is identical.
            if (manifest.packageRefs.isEmpty()) blockers += "cross-runtime restore requires packageRefs"
        }
        return blockers
    }

    fun isSafeRelativePath(path: String): Boolean {
        if (path.isBlank() || path.startsWith('/') || path.contains('\\')) return false
        val segments = path.split('/')
        return segments.none { it.isEmpty() || it == "." || it == ".." }
    }
}

class SnapshotRegistry {
    private val manifests = linkedMapOf<String, SnapshotManifest>()

    @Synchronized
    fun put(manifest: SnapshotManifest) {
        manifests[manifest.id] = manifest
    }

    @Synchronized
    fun get(id: String): SnapshotManifest? = manifests[id]

    @Synchronized
    fun updateState(id: String, state: SnapshotState): SnapshotManifest? {
        val old = manifests[id] ?: return null
        val updated = old.copy(state = state)
        manifests[id] = updated
        return updated
    }

    @Synchronized
    fun list(scope: SnapshotScope? = null): List<SnapshotManifest> =
        manifests.values.filter { scope == null || it.scope == scope }

    @Synchronized
    fun latestGlobalConfig(): SnapshotManifest? =
        manifests.values.filter { it.scope == SnapshotScope.GLOBAL_CONFIG }.maxByOrNull { it.createdAtMs }
}
