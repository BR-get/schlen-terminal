package top.schlen.terminal.coremodel

data class OperationEntity(
    val id: String,
    val type: String,
    val targetType: String,
    val targetId: String,
    val status: String,
    val progress: Int,
    val progressLabel: String,
    val createdAt: Long,
    val updatedAt: Long,
    val startedAt: Long?,
    val finishedAt: Long?,
    val requestedBy: String,
    val idempotencyKey: String,
    val cancelRequested: Boolean,
    val errorCode: String?,
    val errorMessage: String?,
    val resumePayloadRef: String?,
    val resultRef: String?,
    val protocolVersion: Int,
)
