package pt.guimagua.cliente.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.firestore.AppointmentDto
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.domain.model.Appointment
import pt.guimagua.cliente.domain.model.AppointmentStatus
import pt.guimagua.cliente.domain.repository.AppointmentRepository
import java.time.Instant
import java.util.Date
import javax.inject.Inject

class FirestoreAppointmentRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : AppointmentRepository {

    override suspend fun nextVisit(clientId: String, poolId: String, from: Instant): Result<Appointment?> = safeCall {
        // Filtrado pelo cliente (regras de segurança) e pela piscina; só a próxima visita.
        // Precisa do índice composto: client_id + pool_id + status + date (asc).
        val document = firestore.collection(FirestoreCollections.APPOINTMENTS)
            .whereEqualTo("client_id", clientId)
            .whereEqualTo("pool_id", poolId)
            .whereEqualTo("status", AppointmentStatus.SCHEDULED.firestoreValue)
            .whereGreaterThanOrEqualTo("date", Timestamp(Date.from(from)))
            .orderBy("date")
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
            ?: return@safeCall null
        val dto = document.toObject(AppointmentDto::class.java) ?: return@safeCall null
        dto.toDomain(document.id, serviceName(dto.serviceId))
    }

    /** O nome do serviço é um extra: se a leitura falhar, a visita aparece na mesma. */
    private suspend fun serviceName(serviceId: String): String? {
        if (serviceId.isBlank()) return null
        return safeCall {
            firestore.collection(FirestoreCollections.SERVICES).document(serviceId).get().await().getString("name")
        }.getOrNull()
    }
}
