package pt.guimagua.cliente.domain.model

import java.time.Instant

/** Visita agendada (`appointments`). Só os campos que o cliente vê. */
data class Visit(
    val id: String,
    val poolId: String,
    val date: Instant,
    /** `scheduled`, `in_progress`, `completed` ou `cancelled` (D-07). */
    val status: String,
    val techName: String?,
) {
    val isScheduled: Boolean
        get() = status == STATUS_SCHEDULED

    companion object {
        const val STATUS_SCHEDULED = "scheduled"
    }
}
