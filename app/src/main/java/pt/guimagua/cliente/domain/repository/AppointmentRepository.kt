package pt.guimagua.cliente.domain.repository

import pt.guimagua.cliente.domain.model.Appointment
import java.time.Instant

interface AppointmentRepository {
    /** Próxima visita agendada (`scheduled`) da piscina a partir de [from]; `null` se não houver. */
    suspend fun nextVisit(clientId: String, poolId: String, from: Instant): Result<Appointment?>
}
