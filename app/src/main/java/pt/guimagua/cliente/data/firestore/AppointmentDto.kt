package pt.guimagua.cliente.data.firestore

import com.google.firebase.Timestamp
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import pt.guimagua.cliente.domain.model.Appointment
import pt.guimagua.cliente.domain.model.AppointmentStatus

/** Documento de `appointments` (só os campos que a App Cliente usa). */
@IgnoreExtraProperties
data class AppointmentDto(
    @get:PropertyName("pool_id") @set:PropertyName("pool_id") var poolId: String = "",
    @get:PropertyName("client_id") @set:PropertyName("client_id") var clientId: String = "",
    @get:PropertyName("service_id") @set:PropertyName("service_id") var serviceId: String = "",
    @get:PropertyName("date") @set:PropertyName("date") var date: Timestamp? = null,
    @get:PropertyName("status") @set:PropertyName("status") var status: String? = null,
    @get:PropertyName("tech_name") @set:PropertyName("tech_name") var techName: String? = null,
) {
    /** `null` se faltar a data ou o estado for desconhecido: essa visita não é mostrada. */
    fun toDomain(id: String, serviceName: String?): Appointment? {
        val start = date?.toInstant() ?: return null
        val appointmentStatus = AppointmentStatus.fromFirestore(status) ?: return null
        return Appointment(
            id = id,
            poolId = poolId,
            date = start,
            status = appointmentStatus,
            serviceName = serviceName?.takeIf { it.isNotBlank() },
            techName = techName?.takeIf { it.isNotBlank() },
        )
    }
}
