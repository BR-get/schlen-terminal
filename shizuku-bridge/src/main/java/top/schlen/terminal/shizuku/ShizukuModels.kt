package top.schlen.terminal.shizuku

enum class ShizukuAvailability {
    UNKNOWN, UNAVAILABLE, AWAITING_INSTALL, AWAITING_AUTHORIZATION, AUTHORIZED, ERROR,
}

enum class ShizukuCapability { READ, WRITE, SHELL, SPECIAL_DIR }

enum class ShizukuCapabilityState { DISABLED, REQUESTING, GRANTED, DENIED, ERROR }

data class ShizukuEnvironment(
    val availability: ShizukuAvailability = ShizukuAvailability.UNKNOWN,
    val installed: Boolean = false,
    val serverRunning: Boolean = false,
    val uid: Int? = null,
    val userServiceSupported: Boolean = false,
)

data class ShizukuBridgeSettings(
    val enabled: Boolean = false,
    val autoDetect: Boolean = true,
    val requirePerCapabilityAuthorization: Boolean = true,
) {
    fun effectiveAvailability(environment: ShizukuEnvironment): ShizukuAvailability =
        if (!enabled) ShizukuAvailability.UNAVAILABLE else environment.availability
}
