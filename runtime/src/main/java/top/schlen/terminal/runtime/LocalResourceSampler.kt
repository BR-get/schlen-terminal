package top.schlen.terminal.runtime

import android.content.Context
import android.os.StatFs
import top.schlen.terminal.runtime.api.CpuTimes
import top.schlen.terminal.runtime.api.MeminfoParser
import top.schlen.terminal.runtime.api.ProcStatParser
import top.schlen.terminal.runtime.api.ResourceSample
import top.schlen.terminal.runtime.api.RuntimeType
import java.io.File

class LocalResourceSampler(private val context: Context) {
    private var previousCpu: CpuTimes? = null

    @Synchronized
    fun sample(instanceId: String, runtimeType: RuntimeType, processCount: Int = 0): ResourceSample? {
        val statText = runCatching { File("/proc/stat").readText() }.getOrNull() ?: return null
        val currentCpu = ProcStatParser.parseCpuLine(statText) ?: return null
        val cpuPercent = previousCpu?.let { ProcStatParser.cpuPercent(it, currentCpu) } ?: 0.0
        previousCpu = currentCpu

        val memText = runCatching { File("/proc/meminfo").readText() }.getOrNull()
        val memory = memText?.let { MeminfoParser.parse(it) }
        val stat = StatFs(context.filesDir.absolutePath)
        val totalMb = stat.totalBytes / (1024 * 1024)
        val availableMb = stat.availableBytes / (1024 * 1024)
        val usedMb = (totalMb - availableMb).coerceAtLeast(0)

        return ResourceSample(
            instanceId = instanceId,
            runtimeType = runtimeType,
            cpuPercent = cpuPercent,
            memoryUsedMb = memory?.usedMb ?: 0L,
            memoryTotalMb = memory?.totalMb ?: 0L,
            diskUsedMb = usedMb,
            diskTotalMb = totalMb,
            processCount = processCount.coerceAtLeast(0),
            timestampMs = System.currentTimeMillis(),
        )
    }
}
