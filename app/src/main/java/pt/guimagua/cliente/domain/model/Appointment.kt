package pt.guimagua.cliente.domain.model

import java.time.Instant

/** Visita agendada a uma piscina (`appointments`). */
data class Appointment(
    val id: String,
    val poolId: String,
    /** Início previsto; mostrar sempre em `Europe/Lisbon`. */
    val date: Instant,
    val status: AppointmentStatus,
    /** Nome do serviço (`services.name`), se for possível lê-lo. */
    val serviceName: String?,
    /** Nome do técnico desnormalizado (`tech_name`); pode não existir. */
    val techName: String?,
)

/** Estado da visita (`appointments.status`, D-07). */
enum class AppointmentStatus(val firestoreValue: String) {
    SCHEDULED("scheduled"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        /** Devolve `null` para valores desconhecidos, em vez de rebentar a app. */
        fun fromFirestore(value: String?): AppointmentStatus? = entries.firstOrNull { it.firestoreValue == value }
    }
}
