package top.schlen.terminal.runtime

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import top.schlen.terminal.ipc.SnapshotDto
import top.schlen.terminal.runtime.api.CredentialMaskPolicy
import top.schlen.terminal.runtime.api.RuntimeType
import top.schlen.terminal.runtime.api.SnapshotFileEntry
import top.schlen.terminal.runtime.api.SnapshotManifest
import top.schlen.terminal.runtime.api.SnapshotPlanner
import top.schlen.terminal.runtime.api.SnapshotRegistry
import top.schlen.terminal.runtime.api.SnapshotRequest
import top.schlen.terminal.runtime.api.SnapshotScope
import top.schlen.terminal.runtime.api.SnapshotState
import java.io.File
import java.security.MessageDigest

class SnapshotManager(private val context: Context) {
    private val snapshotsDir = File(context.filesDir, "snapshots")
    private val registry = SnapshotRegistry()
    private val configFiles = listOf(
        ".freehand/AGENTS.md",
        ".freehand/config.json",
        ".config/opencode/AGENTS.md",
        ".config/opencode/opencode.json",
        ".grok/rules/schlen-runtime-context.md",
        ".grok/config.toml",
    )

    @Synchronized
    fun create(type: String, targetId: String?, credentialPolicy: String, qemuRunning: Boolean): Result<SnapshotDto> {
        val id = "snap-${System.currentTimeMillis()}"
        val dir = File(snapshotsDir, id)
        val now = System.currentTimeMillis()
        val normalizedType = type.ifBlank { "qemu-disk" }
        return runCatching {
            dir.mkdirs()
            val entries = mutableListOf<SnapshotFileEntry>()
            val scope: SnapshotScope
            val runtimeType: RuntimeType
            val packageRefs = mutableListOf<String>()
            when (normalizedType) {
                "config", "global-config" -> {
                    scope = SnapshotScope.GLOBAL_CONFIG
                    runtimeType = RuntimeType.PROOT
                    val rootfsRoot = File(context.filesDir, "instances/default/root")
                    configFiles.forEach { rel ->
                        if (CredentialMaskPolicy.isSensitive(rel)) return@forEach
                        val source = File(rootfsRoot, rel)
                        if (!source.isFile) return@forEach
                        val dest = File(dir, "config/$rel")
                        dest.parentFile?.mkdirs()
                        source.copyTo(dest, overwrite = true)
                        entries += SnapshotFileEntry("config/$rel", sha256(dest), dest.length(), false)
                    }
                }
                else -> {
                    scope = SnapshotScope.INSTANCE
                    runtimeType = RuntimeType.QEMU_TCG
                    if (qemuRunning) {
                        throw IllegalStateException("instance must be powered off before qemu disk snapshot")
                    }
                    val disk = File(context.filesDir, "qemu/alpine-root.qcow2")
                    if (!disk.isFile) throw IllegalStateException("qemu disk image not found; start QEMU once first")
                    val dest = File(dir, "disk.qcow2")
                    disk.copyTo(dest, overwrite = true)
                    entries += SnapshotFileEntry("disk.qcow2", sha256(dest), dest.length(), false)
                    packageRefs += "qemu-alpine-rootfs"
                }
            }
            val request = SnapshotRequest(
                id = id,
                scope = scope,
                targetId = targetId ?: "default",
                runtimeType = runtimeType,
                instanceRunning = qemuRunning,
                allowRunningCapture = false,
                files = entries,
                packageRefs = packageRefs,
                credentialPolicy = credentialPolicy.ifBlank { CredentialMaskPolicy.MASK },
                createdAtMs = now,
            )
            val plan = SnapshotPlanner.plan(request)
            if (!plan.allowed) {
                throw IllegalStateException("snapshot blocked: ${plan.blockers.joinToString("; ")}")
            }
            val manifest = plan.manifest.copy(state = SnapshotState.COMPLETED)
            writeManifest(File(dir, "manifest.json"), manifest)
            registry.put(manifest)
            SnapshotDto(
                id,
                normalizedType,
                request.targetId ?: "",
                dir.absolutePath,
                entries.joinToString(",") { it.sha256 }.let { if (it.isEmpty()) "" else sha256Text(it) },
                "completed",
                manifest.credentialPolicy,
                now,
            )
        }
    }

    @Synchronized
    fun restore(snapshotId: String, qemuRunning: Boolean): Result<String> {
        return runCatching {
            val dir = File(snapshotsDir, snapshotId)
            val manifestFile = File(dir, "manifest.json")
            if (!manifestFile.isFile) throw IllegalArgumentException("snapshot not found: $snapshotId")
            val manifest = readManifest(manifestFile)
            val blockers = SnapshotPlanner.validateRestore(manifest, manifest.runtimeType, manifest.packageRefs.toSet())
            if (blockers.isNotEmpty()) throw IllegalStateException("restore blocked: ${blockers.joinToString("; ")}")
            manifest.files.forEach { entry ->
                val source = File(dir, entry.relativePath)
                if (!source.isFile) throw IllegalStateException("snapshot file missing: ${entry.relativePath}")
                if (sha256(source) != entry.sha256.lowercase()) {
                    throw IllegalStateException("snapshot checksum mismatch: ${entry.relativePath}")
                }
                val dest = when {
                    entry.relativePath == "disk.qcow2" -> {
                        if (qemuRunning) throw IllegalStateException("stop QEMU before restoring disk snapshot")
                        File(context.filesDir, "qemu/alpine-root.qcow2")
                    }
                    entry.relativePath.startsWith("config/") -> {
                        val rel = entry.relativePath.removePrefix("config/")
                        File(context.filesDir, "instances/default/root/$rel")
                    }
                    else -> throw IllegalStateException("unsupported snapshot path: ${entry.relativePath}")
                }
                dest.parentFile?.mkdirs()
                source.copyTo(dest, overwrite = true)
            }
            registry.updateState(snapshotId, SnapshotState.RESTORED)
            "restored ${manifest.files.size} files from $snapshotId"
        }
    }

    @Synchronized
    fun count(): Int =
        snapshotsDir.listFiles()?.count { it.isDirectory && File(it, "manifest.json").isFile } ?: 0

    @Synchronized
    fun listJson(): String {
        val array = JSONArray()
        val dirs = snapshotsDir.listFiles()?.filter { it.isDirectory }?.sortedBy { it.name } ?: emptyList()
        for (dir in dirs) {
            val file = File(dir, "manifest.json")
            if (!file.isFile) continue
            val manifest = runCatching { readManifest(file) }.getOrNull() ?: continue
            array.put(JSONObject().apply {
                put("id", manifest.id)
                put("scope", manifest.scope.name)
                put("targetId", manifest.targetId ?: "")
                put("createdAt", manifest.createdAtMs)
                put("files", manifest.files.size)
                put("runtimeType", manifest.runtimeType?.name ?: "")
            })
        }
        return array.toString()
    }

    private fun writeManifest(file: File, manifest: SnapshotManifest) {
        val files = JSONArray()
        manifest.files.forEach { entry ->
            files.put(JSONObject().apply {
                put("relativePath", entry.relativePath)
                put("sha256", entry.sha256)
                put("sizeBytes", entry.sizeBytes)
                put("redacted", entry.redacted)
            })
        }
        val obj = JSONObject().apply {
            put("schemaVersion", manifest.schemaVersion)
            put("id", manifest.id)
            put("scope", manifest.scope.name)
            put("targetId", manifest.targetId ?: "")
            put("createdAt", manifest.createdAtMs)
            put("runtimeType", manifest.runtimeType?.name ?: "")
            put("packageRefs", JSONArray(manifest.packageRefs))
            put("files", files)
            put("credentialPolicy", manifest.credentialPolicy)
            put("state", manifest.state.name)
        }
        file.parentFile?.mkdirs()
        file.writeText(obj.toString())
    }

    private fun readManifest(file: File): SnapshotManifest {
        val obj = JSONObject(file.readText())
        val filesArray = obj.optJSONArray("files") ?: JSONArray()
        val files = mutableListOf<SnapshotFileEntry>()
        for (i in 0 until filesArray.length()) {
            val f = filesArray.getJSONObject(i)
            files += SnapshotFileEntry(
                relativePath = f.getString("relativePath"),
                sha256 = f.getString("sha256"),
                sizeBytes = f.getLong("sizeBytes"),
                redacted = f.optBoolean("redacted", false),
            )
        }
        val packagesArray = obj.optJSONArray("packageRefs") ?: JSONArray()
        val packages = mutableListOf<String>()
        for (i in 0 until packagesArray.length()) packages += packagesArray.getString(i)
        return SnapshotManifest(
            schemaVersion = obj.optInt("schemaVersion", 1),
            id = obj.getString("id"),
            scope = SnapshotScope.valueOf(obj.getString("scope")),
            targetId = obj.optString("targetId").ifBlank { null },
            createdAtMs = obj.getLong("createdAt"),
            runtimeType = obj.optString("runtimeType").takeIf { it.isNotBlank() }?.let { RuntimeType.valueOf(it) },
            packageRefs = packages,
            files = files,
            credentialPolicy = obj.optString("credentialPolicy", CredentialMaskPolicy.MASK),
            state = runCatching { SnapshotState.valueOf(obj.optString("state", "COMPLETED")) }.getOrDefault(SnapshotState.COMPLETED),
        )
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    private fun sha256Text(text: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        return digest.digest(text.toByteArray()).joinToString("") { "%02x".format(it) }
    }
}
