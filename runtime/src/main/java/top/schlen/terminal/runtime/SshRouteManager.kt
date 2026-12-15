package top.schlen.terminal.runtime

import org.json.JSONArray
import org.json.JSONObject
import top.schlen.terminal.runtime.api.RuntimeType
import top.schlen.terminal.runtime.api.SshProvisionPlan
import top.schlen.terminal.runtime.api.SshProvisionRequest
import top.schlen.terminal.runtime.api.SshProvisioningPlanner
import top.schlen.terminal.runtime.api.SshRouteTable

class SshRouteManager {
    private val table = SshRouteTable()

    init {
        table.allocate(
            instanceId = "qemu-default",
            runtimeType = RuntimeType.QEMU_TCG,
            publicKeyRef = "schlen-app-ssh",
            preferredPort = 22222,
        )
        table.markHealthy("qemu-default", true)
    }

    @Synchronized
    fun provision(instanceId: String, runtimeType: RuntimeType): SshProvisionPlan {
        val preferred = if (runtimeType == RuntimeType.QEMU_TCG) 22222 else null
        val plan = SshProvisioningPlanner.plan(
            SshProvisionRequest(
                instanceId = instanceId,
                runtimeType = runtimeType,
                publicKeyRef = "schlen-app-ssh",
                preferredPort = preferred,
            ),
            table,
        )
        table.markHealthy(instanceId, true)
        return plan
    }

    @Synchronized
    fun markHealthy(instanceId: String, healthy: Boolean) {
        table.markHealthy(instanceId, healthy)
    }

    @Synchronized
    fun setAuthorized(instanceId: String, authorized: Boolean) {
        table.setAuthorized(instanceId, authorized)
    }

    @Synchronized
    fun statusJson(): String {
        val array = JSONArray()
        table.list().forEach { route ->
            array.put(JSONObject().apply {
                put("instanceId", route.instanceId)
                put("runtimeType", route.runtimeType.name)
                put("address", route.address)
                put("port", route.hostPort)
                put("keyRef", route.publicKeyRef)
                put("authorized", route.authorized)
                put("healthy", route.healthy)
            })
        }
        return array.toString()
    }

    @Synchronized
    fun connectionCommand(instanceId: String): String? =
        table.connectionInfo(instanceId)?.command?.joinToString(" ")
}
