package top.schlen.terminal.runtime.api

data class PackageIdentity(
    val id: String,
    val version: String,
) {
    val key: String get() = "$id-$version"
}

data class SharedPackageInstallRequest(
    val packageId: String,
    val packageVersion: String,
    val artifactFileName: String,
    val sha256: String,
    val architecture: String = "aarch64",
    val libc: String = "musl",
    val distroFamily: String = "alpine",
    val runtimeType: RuntimeType,
    val instanceId: String,
    val packageTransferPath: String,
    val packageRoot: String = "/opt/schlen/packages",
    val requiredRootfsPackages: List<String> = emptyList(),
    val promptLayerIds: List<String> = listOf("schlen-runtime-context"),
)

data class SharedPackageInstallPlan(
    val packageDir: String,
    val stagingDir: String,
    val markerFile: String,
    val installScript: String,
    val requiredRootfsPackages: List<String>,
    val promptLayerIds: List<String>,
)

object SharedAgentPackageInstaller {
    private val safeSegment = Regex("^[A-Za-z0-9._-]+$")
    private val sha256Pattern = Regex("^[0-9a-f]{64}$")

    fun validate(request: SharedPackageInstallRequest): List<String> {
        val errors = mutableListOf<String>()
        if (!safeSegment.matches(request.packageId)) errors += "invalid packageId"
        if (!safeSegment.matches(request.packageVersion)) errors += "invalid packageVersion"
        if (request.artifactFileName.contains('/') || request.artifactFileName.contains("..")) {
            errors += "invalid artifactFileName"
        }
        if (!sha256Pattern.matches(request.sha256.lowercase())) errors += "invalid sha256"
        if (request.architecture != "aarch64") errors += "unsupported architecture: ${request.architecture}"
        if (request.libc != "musl") errors += "unsupported libc: ${request.libc}"
        if (request.distroFamily != "alpine") errors += "unsupported distroFamily: ${request.distroFamily}"
        if (request.instanceId.isBlank()) errors += "instanceId is blank"
        if (request.packageTransferPath.isBlank()) errors += "packageTransferPath is blank"
        if (request.packageRoot.startsWith("/") == false) errors += "packageRoot must be absolute"
        if (request.packageRoot.split('/').any { it == ".." }) errors += "packageRoot contains traversal"
        if (request.packageTransferPath.contains('\'') || request.packageRoot.contains('\'')) {
            errors += "paths must not contain single quotes"
        }
        return errors
    }

    fun plan(request: SharedPackageInstallRequest): Result<SharedPackageInstallPlan> {
        val errors = validate(request)
        if (errors.isNotEmpty()) return Result.failure(IllegalArgumentException(errors.joinToString("; ")))

        val root = request.packageRoot.trimEnd('/')
        val packageKey = "${request.packageId}-${request.packageVersion}"
        val packageDir = "$root/$packageKey"
        val stagingDir = "$root/.staging/$packageKey"
        val markerRoot = "$root/.markers"
        val markerFile = "$markerRoot/${request.packageId}.installed"
        val sha = request.sha256.lowercase()

        val script = buildString {
            appendLine("#!/bin/sh")
            appendLine("set -eu")
            appendLine("export HOME=/root")
            appendLine("export PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin")
            appendLine("SRC='${request.packageTransferPath}'")
            appendLine("PKG_DIR='$packageDir'")
            appendLine("STAGE='$stagingDir'")
            appendLine("MARKER='$markerFile'")
            appendLine("mkdir -p '$root' '$root/.staging' '$markerRoot'")
            appendLine("printf '%s  %s\\n' '$sha' \"\$SRC\" | sha256sum -c - >/dev/null")
            appendLine("rm -rf \"\$STAGE\"")
            appendLine("mkdir -p \"\$STAGE\"")
            appendLine("zstd -d -c \"\$SRC\" | tar -xf - -C \"\$STAGE\"")
            appendLine("(cd \"\$STAGE\" && sha256sum -c checksums.sha256 >/dev/null)")
            appendLine("rm -rf \"\$PKG_DIR\"")
            appendLine("mv \"\$STAGE\" \"\$PKG_DIR\"")
            appendLine("(cd \"\$PKG_DIR\" && sh install.sh)")
            appendLine("printf '%s %s %s\\n' '${request.packageId}' '${request.packageVersion}' '$sha' > \"\$MARKER\"")
            appendLine("rm -f \"\$SRC\"")
        }

        return Result.success(
            SharedPackageInstallPlan(
                packageDir = packageDir,
                stagingDir = stagingDir,
                markerFile = markerFile,
                installScript = script,
                requiredRootfsPackages = request.requiredRootfsPackages,
                promptLayerIds = request.promptLayerIds,
            ),
        )
    }
}
