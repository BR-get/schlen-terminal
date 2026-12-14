package top.schlen.terminal.coremodel

data class InstanceEntity(
    val id: String,
    val name: String,
    val distro: String,
    val status: String,
    val rootfsPath: String,
    val workingDirRef: String?,
    val environmentProfileRef: String?,
    val createdAt: Long,
    val updatedAt: Long,
)

data class AgentSessionEntity(
    val id: String,
    val title: String,
    val engineRef: String,
    val providerRef: String,
    val providerSnapshotRef: String,
    val instanceRef: String,
    val promptHookProfileRef: String?,
    val status: String,
    val workingDirRef: String?,
    val environmentProfileRef: String?,
    val migrationType: String,
    val createdAt: Long,
    val updatedAt: Long,
)

data class EngineRecordEntity(
    val id: String,
    val name: String,
    val version: String,
    val installStatus: String,
    val executablePath: String?,
    val capabilityFlags: String,
)

data class ProviderProfileEntity(
    val id: String,
    val name: String,
    val baseUrl: String,
    val credentialRefId: String?,
    val modelAllowlist: String?,
    val realmBinding: String?,
    val sourceHeaderPolicy: String?,
    val promptHookProfileRef: String?,
)

data class PluginRecordEntity(
    val id: String,
    val name: String,
    val version: String,
    val installStatus: String,
    val runtimeStatus: String,
    val capabilityGrants: String,
)

data class SnapshotRecordEntity(
    val id: String,
    val type: String,
    val targetId: String?,
    val path: String,
    val hash: String,
    val status: String,
    val credentialPolicy: String,
    val createdAt: Long,
)

data class CredentialRefEntity(
    val id: String,
    val label: String,
    val kind: String,
    val maskedHint: String,
    val keystoreAliasRef: String,
    val createdAt: Long,
)
