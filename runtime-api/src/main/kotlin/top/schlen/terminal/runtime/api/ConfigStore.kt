package top.schlen.terminal.runtime.api

data class AgentConfigProjection(
    val agentId: String,
    val instanceId: String,
    val configPath: String,
    val sessionPath: String,
    val providerRef: String,
    val credentialRef: String?,
    val projectionVersion: Int,
)

class SharedConfigStore {
    private val projections = linkedMapOf<String, MutableList<AgentConfigProjection>>()

    @Synchronized
    fun publish(projection: AgentConfigProjection) {
        val list = projections.getOrPut(projection.agentId) { mutableListOf() }
        val index = list.indexOfFirst { it.instanceId == projection.instanceId }
        if (index >= 0) list[index] = projection else list += projection
    }

    @Synchronized
    fun forInstance(instanceId: String): List<AgentConfigProjection> =
        projections.values.flatten().filter { it.instanceId == instanceId }

    @Synchronized
    fun latestForAgent(agentId: String): AgentConfigProjection? =
        projections[agentId]?.maxByOrNull { it.projectionVersion }

    @Synchronized
    fun removeInstance(instanceId: String) {
        projections.values.forEach { list ->
            list.removeAll { it.instanceId == instanceId }
        }
    }

    @Synchronized
    fun forAgent(agentId: String): List<AgentConfigProjection> =
        projections[agentId]?.toList().orEmpty()

    @Synchronized
    fun all(): List<AgentConfigProjection> =
        projections.values.flatten()
}
