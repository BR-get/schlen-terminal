package top.schlen.terminal.runtime.api

data class SshRoute(
    val instanceId: String,
    val runtimeType: RuntimeType,
    val scheme: String = "ssh",
    val address: String,
    val hostPort: Int,
    val publicKeyRef: String,
    val authorized: Boolean,
    val healthy: Boolean,
)

class SshRouteTable {
    private val routes = linkedMapOf<String, SshRoute>()
    private val usedPorts = hashSetOf<Int>()

    @Synchronized
    fun allocate(
        instanceId: String,
        runtimeType: RuntimeType,
        publicKeyRef: String,
        preferredPort: Int? = null,
    ): SshRoute {
        remove(instanceId)
        val port = allocatePort(preferredPort)
        val route = SshRoute(
            instanceId = instanceId,
            runtimeType = runtimeType,
            address = "127.0.0.1",
            hostPort = port,
            publicKeyRef = publicKeyRef,
            authorized = true,
            healthy = false,
        )
        routes[instanceId] = route
        return route
    }

    @Synchronized
    fun remove(instanceId: String) {
        val old = routes.remove(instanceId) ?: return
        usedPorts.remove(old.hostPort)
    }

    @Synchronized
    fun markHealthy(instanceId: String, healthy: Boolean) {
        val old = routes[instanceId] ?: return
        routes[instanceId] = old.copy(healthy = healthy)
    }

    @Synchronized
    fun list(): List<SshRoute> = routes.values.toList()

    private fun allocatePort(preferred: Int?): Int {
        if (preferred != null && preferred !in usedPorts && preferred in PORT_RANGE) {
            usedPorts += preferred
            return preferred
        }
        var candidate = PORT_START
        while (candidate <= PORT_END) {
            if (candidate !in usedPorts) {
                usedPorts += candidate
                return candidate
            }
            candidate++
        }
        throw IllegalStateException("No free SSH host ports")
    }

    companion object {
        private const val PORT_START = 22200
        private const val PORT_END = 23200
        private val PORT_RANGE = PORT_START..PORT_END
    }
}
