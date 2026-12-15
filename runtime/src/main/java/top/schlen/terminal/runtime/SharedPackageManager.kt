package top.schlen.terminal.runtime

import android.content.Context
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject
import top.schlen.terminal.native_runtime.PtyNative
import top.schlen.terminal.runtime.api.RuntimeType
import top.schlen.terminal.runtime.api.SharedAgentPackageInstaller
import top.schlen.terminal.runtime.api.SharedPackageInstallRequest
import java.io.File
import java.util.concurrent.CopyOnWriteArrayList

data class BundledAgentPackage(
    val id: String,
    val version: String,
    val artifact: String,
    val sha256: String,
    val executable: String,
    val requiredRootfsPackages: List<String>,
)

class SharedPackageManager(
    private val context: Context,
    private val nativeLibraryDir: String,
    private val rootfsPath: String,
) {
    private val native = PtyNative.instance
    private val log = CopyOnWriteArrayList<String>()

    val catalog: List<BundledAgentPackage> = listOf(
        BundledAgentPackage(
            "freehand", "0.1.5", "freehand-0.1.5-aarch64-musl-alpine.tar.zst",
            "bd410a1f76a272f6e8e57db751800844167c6fa9fb795ebe4edf59df797c43a6",
            "/usr/local/bin/freehand", listOf("python3", "py3-pip", "zstd"),
        ),
        BundledAgentPackage(
            "opencode", "2.5.1", "opencode-2.5.1-aarch64-musl-alpine.tar.zst",
            "8e11c559cf02836831ea4d4c576d35dda20647cffbd75fef4c8fa3af014fe5f1",
            "/usr/local/bin/opencode", listOf("libstdc++", "zstd"),
        ),
        BundledAgentPackage(
            "grok-build", "1.0.45", "grok-build-1.0.45-aarch64-musl-alpine.tar.zst",
            "03d7d7a2bd93ef2f733d88700c461dc98af8b524fc605c33f8529da1aae5554b",
            "/usr/local/bin/grok", listOf("zstd"),
        ),
    )

    fun find(id: String, version: String? = null): BundledAgentPackage? =
        catalog.firstOrNull { it.id == id && (version.isNullOrBlank() || it.version == version) }

    fun statusJson(): String {
        val rootfs = File(rootfsPath)
        val array = JSONArray()
        catalog.forEach { pkg ->
            val marker = File(rootfs, "opt/schlen/packages/.markers/${pkg.id}.installed")
            val bin = File(rootfs, pkg.executable.trimStart('/'))
            val installed = marker.exists() || bin.exists()
            array.put(JSONObject().apply {
                put("id", pkg.id)
                put("version", pkg.version)
                put("installed", installed)
                put("marker", marker.exists())
            })
        }
        return array.toString()
    }

    fun install(runtimeType: RuntimeType, packageId: String, version: String?): Result<String> {
        if (runtimeType != RuntimeType.PROOT) {
            return Result.failure(IllegalArgumentException("QEMU package install is not wired through runtime yet"))
        }
        val pkg = find(packageId, version)
            ?: return Result.failure(IllegalArgumentException("unknown package: $packageId"))
        val rootfs = File(rootfsPath)
        if (!rootfs.isDirectory) return Result.failure(IllegalStateException("PRoot rootfs not installed"))
        val installDir = File(rootfs, "root/.schlen-install").apply { mkdirs() }
        val staged = File(installDir, pkg.artifact)
        runCatching {
            context.assets.open(pkg.artifact).use { input ->
                staged.outputStream().use { output -> input.copyTo(output) }
            }
        }.onFailure { return Result.failure(it) }

        val request = SharedPackageInstallRequest(
            packageId = pkg.id,
            packageVersion = pkg.version,
            artifactFileName = pkg.artifact,
            sha256 = pkg.sha256,
            runtimeType = runtimeType,
            instanceId = "default",
            packageTransferPath = "/root/.schlen-install/${pkg.artifact}",
            requiredRootfsPackages = pkg.requiredRootfsPackages,
        )
        val plan = SharedAgentPackageInstaller.plan(request).getOrElse { return Result.failure(it) }
        val installScript = File(installDir, "install.sh")
        installScript.writeText(plan.installScript)
        val exitFile = File(installDir, "exit")
        exitFile.delete()
        val wrapper = File(installDir, "run.sh")
        wrapper.writeText(
            "#!/bin/sh\nsh /root/.schlen-install/install.sh\nrc=\$?\necho \$rc > /root/.schlen-install/exit\nexit \$rc\n",
        )

        val proot = File(nativeLibraryDir, "libproot.so")
        val loader = File(nativeLibraryDir, "libproot_loader.so")
        if (!proot.exists()) return Result.failure(IllegalStateException("libproot.so missing"))
        val env = "HOME=/root PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin USER=root LOGNAME=root " +
            (if (loader.exists()) "PROOT_LOADER=${loader.absolutePath} " else "")
        val command = "$env${proot.absolutePath} -r ${rootfs.absolutePath} -b /proc -0 /bin/sh /root/.schlen-install/run.sh"
        val buffer = StringBuilder()
        val callback = PtyNative.OutputCallback { bytes ->
            buffer.append(String(bytes))
            if (buffer.length > 6000) buffer.delete(0, buffer.length - 4000)
        }
        val sessionId = native.nativeOpen(command, callback)
        if (sessionId < 0) return Result.failure(IllegalStateException("failed to open installer PTY"))
        try {
            val deadline = System.currentTimeMillis() + 180_000L
            while (!exitFile.exists() && System.currentTimeMillis() < deadline) {
                Thread.sleep(250)
            }
            if (!exitFile.exists()) {
                return Result.failure(IllegalStateException("package install timed out; tail=${buffer.takeLast(400)}"))
            }
            val rc = exitFile.readText().trim().toIntOrNull() ?: -1
            val tail = buffer.toString().takeLast(600)
            if (rc != 0) {
                return Result.failure(IllegalStateException("install exit=$rc; tail=$tail"))
            }
            return Result.success(tail)
        } finally {
            runCatching { native.nativeClose(sessionId) }
            runCatching { wrapper.delete() }
            runCatching { installScript.delete() }
        }
    }
}
