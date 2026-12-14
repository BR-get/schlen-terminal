package top.schlen.terminal.runtime

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.URL
import java.security.MessageDigest
import java.util.zip.GZIPInputStream
import org.apache.commons.compress.archivers.tar.TarArchiveInputStream

class AlpineRootfsManager(private val context: Context) {
    private val root = File(context.filesDir, "instances/default")
    private val cache = File(context.cacheDir, "downloads")
    private val version = "3.25.0"
    private val fileName = "alpine-minirootfs-$version-aarch64.tar.gz"
    private val expectedSha256 = "d5b86450b26f7c28fd3a9384615e5b7054d1fb16addcabd8444478598dfb7672"

    fun isInstalled(): Boolean = File(root, "bin/sh").exists()

    fun install(alpineBaseUrl: String): Boolean {
        if (isInstalled()) return true
        cache.mkdirs()
        root.mkdirs()

        val archive = File(cache, fileName)
        if (!archive.exists() || !archive.sha256().equals(expectedSha256, ignoreCase = true)) {
            URL(alpineBaseUrl + fileName).openStream().use { input ->
                FileOutputStream(archive).use { output -> input.copyTo(output) }
            }
        }
        if (!archive.sha256().equals(expectedSha256, ignoreCase = true)) return false

        GZIPInputStream(archive.inputStream()).use { gzip ->
            TarArchiveInputStream(gzip).use { tar ->
                var entry = tar.nextTarEntry
                while (entry != null) {
                    val safeName = entry.name.removePrefix("./").replace("\\", "/")
                    if (safeName.startsWith("../") || safeName.contains("/../")) {
                        entry = tar.nextTarEntry
                        continue
                    }
                    val target = File(root, safeName)
                    if (entry.isDirectory) {
                        target.mkdirs()
                    } else {
                        target.parentFile?.mkdirs()
                        FileOutputStream(target).use { output -> tar.copyTo(output) }
                        if (entry.mode and 0b111000 != 0) target.setExecutable(true, false)
                    }
                    entry = tar.nextTarEntry
                }
            }
        }
        return isInstalled()
    }

    fun path(): String = root.absolutePath

    private fun File.sha256(): String {
        if (!exists()) return ""
        val digest = MessageDigest.getInstance("SHA-256")
        inputStream().use { input ->
            val buffer = ByteArray(8192)
            while (true) {
                val n = input.read(buffer)
                if (n <= 0) break
                digest.update(buffer, 0, n)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
