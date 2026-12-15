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
        authorized: Boolean = true,
    ): SshRoute {
        remove(instanceId)
        val port = allocatePort(preferredPort)
        val route = SshRoute(
            instanceId = instanceId,
            runtimeType = runtimeType,
            address = "127.0.0.1",
            hostPort = port,
            publicKeyRef = publicKeyRef,
            authorized = authorized,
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
    fun restore(
        instanceId: String,
        runtimeType: RuntimeType,
        publicKeyRef: String,
        hostPort: Int,
        authorized: Boolean,
        healthy: Boolean,
    ): SshRoute {
        remove(instanceId)
        val port = if (hostPort in PORT_RANGE && hostPort !in usedPorts) {
            usedPorts += hostPort
            hostPort
        } else {
            allocatePort(null)
        }
        val route = SshRoute(
            instanceId = instanceId,
            runtimeType = runtimeType,
            address = "127.0.0.1",
            hostPort = port,
            publicKeyRef = publicKeyRef,
            authorized = authorized,
            healthy = healthy,
        )
        routes[instanceId] = route
        return route
    }

    @Synchronized
    fun setAuthorized(instanceId: String, authorized: Boolean): SshRoute? {
        val old = routes[instanceId] ?: return null
        val updated = old.copy(authorized = authorized)
        routes[instanceId] = updated
        return updated
    }

    @Synchronized
    fun get(instanceId: String): SshRoute? = routes[instanceId]

    @Synchronized
    fun routeForPort(hostPort: Int): SshRoute? = routes.values.firstOrNull { it.hostPort == hostPort }

    @Synchronized
    fun list(): List<SshRoute> = routes.values.toList()

    @Synchronized
    fun connectionInfo(instanceId: String): SshConnectionInfo? {
        val route = routes[instanceId] ?: return null
        if (!route.authorized) return null
        return SshConnectionInfo(
            instanceId = route.instanceId,
            runtimeType = route.runtimeType,
            address = route.address,
            port = route.hostPort,
            keyRef = route.publicKeyRef,
            command = listOf("ssh", "-i", route.publicKeyRef, "-p", route.hostPort.toString(), "root@${route.address}"),
        )
    }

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

data class SshConnectionInfo(
    val instanceId: String,
    val runtimeType: RuntimeType,
    val address: String,
    val port: Int,
    val keyRef: String,
    val command: List<String>,
)

data class SshProvisionRequest(
    val instanceId: String,
    val runtimeType: RuntimeType,
    val publicKeyRef: String,
    val publicKey: String? = null,
    val preferredPort: Int? = null,
    val guestPort: Int = 22,
)

data class SshProvisionPlan(
    val route: SshRoute,
    val authorizedKeysPath: String,
    val authorizedKeysContent: String?,
    val sshdListenPort: Int,
    val hostForwardArguments: List<String>,
    val guestSshdConfigLines: List<String>,
)

object SshProvisioningPlanner {
    const val AUTHORIZED_KEYS_PATH = "/root/.ssh/authorized_keys"
    const val GUEST_SSHD_PORT = 22

    fun plan(request: SshProvisionRequest, table: SshRouteTable): SshProvisionPlan {
        val route = table.allocate(
            instanceId = request.instanceId,
            runtimeType = request.runtimeType,
            publicKeyRef = request.publicKeyRef,
            preferredPort = request.preferredPort,
        )
        val guestPort = if (request.runtimeType == RuntimeType.PROOT) {
            route.hostPort
        } else {
            request.guestPort.coerceIn(1, 65535)
        }
        val forwardArgs = if (request.runtimeType == RuntimeType.QEMU_TCG) {
            listOf(
                "-netdev",
                "user,id=net0,hostfwd=tcp:${route.address}:${route.hostPort}-:$guestPort",
            )
        } else {
            emptyList()
        }
        val configLines = listOf(
            "Port $guestPort",
            "PermitRootLogin yes",
            "PubkeyAuthentication yes",
            "PasswordAuthentication no",
            "AuthorizedKeysFile .ssh/authorized_keys",
        )
        return SshProvisionPlan(
            route = route,
            authorizedKeysPath = AUTHORIZED_KEYS_PATH,
            authorizedKeysContent = request.publicKey?.trim()?.takeIf { it.isNotEmpty() }?.plus("\n"),
            sshdListenPort = guestPort,
            hostForwardArguments = forwardArgs,
            guestSshdConfigLines = configLines,
        )
    }
}
