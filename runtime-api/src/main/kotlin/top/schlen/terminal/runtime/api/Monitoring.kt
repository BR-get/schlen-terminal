package top.schlen.terminal.runtime.api

data class CpuTimes(
    val totalJiffies: Long,
    val idleJiffies: Long,
)

data class MemoryInfo(
    val totalMb: Long,
    val availableMb: Long,
) {
    val usedMb: Long get() = (totalMb - availableMb).coerceAtLeast(0)
    val usedPercent: Double get() = if (totalMb <= 0) 0.0 else usedMb * 100.0 / totalMb
}

object ProcStatParser {
    fun parseCpuLine(text: String): CpuTimes? {
        val line = text.lineSequence().firstOrNull { it.startsWith("cpu ") } ?: return null
        val parts = line.trim().split(Regex("\\s+"))
        if (parts.size < 5) return null
        val values = parts.drop(1).mapNotNull { it.toLongOrNull() }
        if (values.size < 4) return null
        val idle = values[3] + (values.getOrNull(4) ?: 0L)
        return CpuTimes(totalJiffies = values.sum(), idleJiffies = idle)
    }

    fun cpuPercent(previous: CpuTimes, current: CpuTimes): Double {
        val totalDelta = current.totalJiffies - previous.totalJiffies
        val idleDelta = current.idleJiffies - previous.idleJiffies
        if (totalDelta <= 0) return 0.0
        return ((totalDelta - idleDelta).toDouble() / totalDelta * 100.0).coerceIn(0.0, 100.0)
    }
}

object MeminfoParser {
    fun parse(text: String): MemoryInfo? {
        var totalKb: Long? = null
        var availableKb: Long? = null
        var freeKb: Long? = null
        text.lineSequence().forEach { line ->
            val parts = line.trim().split(Regex("\\s+"))
            if (parts.size < 2) return@forEach
            val kb = parts[1].toLongOrNull() ?: return@forEach
            when (parts[0]) {
                "MemTotal:" -> totalKb = kb
                "MemAvailable:" -> availableKb = kb
                "MemFree:" -> freeKb = kb
            }
        }
        val total = totalKb ?: return null
        val available = availableKb ?: freeKb ?: return null
        return MemoryInfo(totalMb = total / 1024, availableMb = available / 1024)
    }
}

data class ResourceSample(
    val instanceId: String,
    val runtimeType: RuntimeType,
    val cpuPercent: Double,
    val memoryUsedMb: Long,
    val memoryTotalMb: Long,
    val diskUsedMb: Long,
    val diskTotalMb: Long,
    val processCount: Int,
    val timestampMs: Long,
)

enum class ResourceAlertLevel { OK, WARN, CRITICAL }

data class ResourceThresholds(
    val cpuWarnPercent: Double = 85.0,
    val cpuCriticalPercent: Double = 95.0,
    val memoryWarnPercent: Double = 90.0,
    val memoryCriticalPercent: Double = 96.0,
    val diskWarnPercent: Double = 90.0,
    val diskCriticalPercent: Double = 95.0,
)

data class ResourceAlert(
    val instanceId: String,
    val level: ResourceAlertLevel,
    val reasons: List<String>,
)

class ResourceMonitor(private val historyLimit: Int = 60) {
    private val history = linkedMapOf<String, ArrayDeque<ResourceSample>>()
    private var thresholds = ResourceThresholds()

    fun updateThresholds(value: ResourceThresholds) {
        thresholds = value
    }

    @Synchronized
    fun record(sample: ResourceSample): ResourceAlert {
        val queue = history.getOrPut(sample.instanceId) { ArrayDeque() }
        queue.addLast(sample)
        while (queue.size > historyLimit.coerceAtLeast(1)) queue.removeFirst()
        return evaluate(sample, thresholds)
    }

    @Synchronized
    fun latest(instanceId: String): ResourceSample? = history[instanceId]?.lastOrNull()

    @Synchronized
    fun history(instanceId: String, limit: Int = historyLimit): List<ResourceSample> {
        val queue = history[instanceId] ?: return emptyList()
        return queue.toList().takeLast(limit.coerceAtLeast(0))
    }

    @Synchronized
    fun clear(instanceId: String) {
        history.remove(instanceId)
    }

    fun evaluate(sample: ResourceSample, thresholds: ResourceThresholds = this.thresholds): ResourceAlert {
        val memoryPercent = if (sample.memoryTotalMb > 0) {
            sample.memoryUsedMb * 100.0 / sample.memoryTotalMb
        } else {
            0.0
        }
        val diskPercent = if (sample.diskTotalMb > 0) {
            sample.diskUsedMb * 100.0 / sample.diskTotalMb
        } else {
            0.0
        }
        val critical = mutableListOf<String>()
        val warn = mutableListOf<String>()
        when {
            sample.cpuPercent >= thresholds.cpuCriticalPercent -> critical += "cpu"
            sample.cpuPercent >= thresholds.cpuWarnPercent -> warn += "cpu"
        }
        when {
            memoryPercent >= thresholds.memoryCriticalPercent -> critical += "memory"
            memoryPercent >= thresholds.memoryWarnPercent -> warn += "memory"
        }
        when {
            diskPercent >= thresholds.diskCriticalPercent -> critical += "disk"
            diskPercent >= thresholds.diskWarnPercent -> warn += "disk"
        }
        return when {
            critical.isNotEmpty() -> ResourceAlert(sample.instanceId, ResourceAlertLevel.CRITICAL, critical + warn)
            warn.isNotEmpty() -> ResourceAlert(sample.instanceId, ResourceAlertLevel.WARN, warn)
            else -> ResourceAlert(sample.instanceId, ResourceAlertLevel.OK, emptyList())
        }
    }
}
