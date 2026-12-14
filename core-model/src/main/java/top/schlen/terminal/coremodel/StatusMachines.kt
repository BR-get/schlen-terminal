package top.schlen.terminal.coremodel

object StatusMachines {
    private val allowed = mapOf(
        "Instance" to mapOf(
            "" to setOf("creating", "ready"),
            "creating" to setOf("ready", "error", "interrupted"),
            "ready" to setOf("starting", "stopped", "error"),
            "starting" to setOf("running", "error", "interrupted"),
            "running" to setOf("stopping", "error", "interrupted"),
            "stopping" to setOf("stopped", "error", "interrupted"),
            "stopped" to setOf("starting", "ready"),
            "error" to setOf("stopped", "ready"),
            "interrupted" to setOf("stopped", "ready"),
        ),
        "Operation" to mapOf(
            "" to setOf("queued"),
            "queued" to setOf("running", "cancelled", "interrupted"),
            "running" to setOf("completed", "failed", "cancelling", "interrupted"),
            "cancelling" to setOf("cancelled", "completed", "failed", "interrupted"),
            "completed" to emptySet(),
            "cancelled" to emptySet(),
            "failed" to emptySet(),
            "interrupted" to setOf("queued", "cancelled"),
        ),
    )

    fun canTransition(kind: String, from: String, to: String): Boolean =
        allowed[kind]?.get(from)?.contains(to) ?: false
}
