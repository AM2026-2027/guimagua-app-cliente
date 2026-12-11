package pt.guimagua.cliente.data.model

enum class AppointmentStatus(val value: String) {
    SCHEDULED("scheduled"),
    IN_PROGRESS("in_progress"),
    COMPLETED("completed"),
    CANCELLED("cancelled");

    companion object {
        fun fromValue(value: String): AppointmentStatus {
            // TODO: Tratar valores desconhecidos sem fallback silencioso conforme instrução da equipa
            return entries.find { it.value == value } ?: SCHEDULED
        }
    }
}

enum class ServiceType(val value: String) {
    MAINTENANCE("maintenance"),
    REPAIR("repair"),
    COMMERCIAL_SURVEY("commercial_survey");

    companion object {
        fun fromValue(value: String): ServiceType {
            // TODO: Tratar valores desconhecidos sem fallback silencioso conforme instrução da equipa
            return entries.find { it.value == value } ?: MAINTENANCE
        }
    }
}

data class Appointment(
    val id: String,
    val poolId: String,
    val techId: String,
    val serviceId: String,
    val date: Long, // Epoch millis (convertido para Timestamp no Firestore real)
    val checkinTimestamp: Long?,
    val status: AppointmentStatus,
    val checklistResults: Map<String, Boolean>, // Suposição: Map<String, Boolean> por confirmar com a equipa Android
    val notes: String,
    val anomalyReported: Boolean,
    val photoPaths: List<String>,
    val reportPdfPath: String?
)

data class Service(
    val id: String,
    val name: String,
    val type: ServiceType,
    val checklistTemplate: List<String>,
    val defaultDurationMin: Int
)

data class Pool(
    val id: String,
    val localAddress: String,
    val treatmentType: String
)

data class HistoryPage(
    val items: List<Appointment>,
    val nextCursor: Long?
)
