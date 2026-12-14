package pt.guimagua.cliente.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.storage.FirebaseStorage
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.asFiniteDouble
import pt.guimagua.cliente.data.firestore.asInstantOrNull
import pt.guimagua.cliente.domain.reports.CompletedVisit
import pt.guimagua.cliente.domain.reports.QuoteLine
import pt.guimagua.cliente.domain.reports.Reading
import pt.guimagua.cliente.domain.reports.ReportRules
import pt.guimagua.cliente.domain.reports.TicketQuote
import pt.guimagua.cliente.domain.reports.UsedProduct
import pt.guimagua.cliente.domain.reports.VisitPage
import pt.guimagua.cliente.domain.repository.ReportRepository
import java.time.Instant
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Arquivo de relatórios (RF-CLI03). "Histórico de visitas" precisa do índice composto `appointments`
 * (`client_id` ↑, `pool_id` ↑, `status` ↑, `date` ↓); as consultas filtram pelo `client_id` da ficha, como
 * exigem as regras.
 */
@Singleton
class FirestoreReportRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
    private val storage: FirebaseStorage,
) : ReportRepository {

    // Até [limit] leituras por página.
    override suspend fun completedVisits(clientId: String, poolId: String, after: Instant?, limit: Int): Result<VisitPage> =
        runCatchingFirebase {
            var query = firestore.collection(FirestoreCollections.APPOINTMENTS)
                .whereEqualTo("client_id", clientId)
                .whereEqualTo("pool_id", poolId)
                .whereEqualTo("status", COMPLETED)
                .orderBy(DATE, Query.Direction.DESCENDING)
            if (after != null) query = query.startAfter(Timestamp(after.epochSecond, after.nano))
            val documents = query.limit(limit.toLong()).get().await().documents
            val last = documents.lastOrNull()?.get(DATE).asInstantOrNull()
            VisitPage(documents.mapNotNull { it.toVisit() }, nextAfter = last.takeIf { documents.size == limit })
        }

    // Só igualdades: sem índice composto. Normalmente 1 leitura (uma por intervenção).
    override suspend fun readings(poolId: String, appointmentId: String): Result<List<Reading>> = runCatchingFirebase {
        firestore.collection(FirestoreCollections.POOL_READINGS)
            .whereEqualTo("pool_id", poolId)
            .whereEqualTo("appointment_id", appointmentId)
            .limit(MAX_READINGS)
            .get().await()
            .documents.map { document ->
                Reading(
                    timestamp = document.get("timestamp").asInstantOrNull(),
                    ph = document.get("ph_level").asFiniteDouble(),
                    chlorine = document.get("chlorine_ppm").asFiniteDouble(),
                    temperature = document.get("temperature_c").asFiniteDouble(),
                    salinity = document.get("salinity_gl").asFiniteDouble(),
                )
            }
    }

    // 1 leitura.
    override suspend fun ticketQuote(ticketId: String): Result<TicketQuote?> = runCatchingFirebase {
        val document = firestore.collection(FirestoreCollections.TICKETS).document(ticketId).get().await()
        if (!document.exists()) return@runCatchingFirebase null
        val diagnosis = document.get("diagnosis") as? Map<*, *>
        TicketQuote(
            quoteStatus = document.getString("quote_status"),
            diagnosisAppointmentId = diagnosis?.get("appointment_id") as? String,
            lines = (document.get("quote_items") as? List<*>).orEmpty().mapNotNull { item ->
                val line = item as? Map<*, *> ?: return@mapNotNull null
                val description = (line["description"] as? String)?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                QuoteLine(
                    description = description.trim(),
                    quantity = line["quantity"].asFiniteDouble()?.takeIf { it > 0 } ?: 1.0,
                    unitPrice = line["unit_price"].asFiniteDouble()?.takeIf { it >= 0 },
                )
            },
        )
    }

    override suspend fun photo(path: String): Result<ByteArray> = runCatchingFirebase {
        storage.reference.child(path).getBytes(MAX_PHOTO_BYTES).await()
    }

    private fun DocumentSnapshot.toVisit(): CompletedVisit? {
        val date = get(DATE).asInstantOrNull() ?: return null
        val checklist = (get("checklist_results") as? Map<*, *>).orEmpty()
            .mapNotNull { (key, value) -> (key as? String)?.let { it to (value == true) } }
            .toMap()
        return CompletedVisit(
            id = id,
            poolId = getString("pool_id").orEmpty(),
            date = date,
            checkinAt = get("checkin_timestamp").asInstantOrNull(),
            checkoutAt = get("checkout_timestamp").asInstantOrNull(),
            serviceName = getString("service_name")?.takeIf { it.isNotBlank() },
            servicePrice = get("service_price").asFiniteDouble()?.takeIf { it >= 0 },
            techName = getString("tech_name")?.takeIf { it.isNotBlank() },
            techNotes = getString("tech_notes")?.takeIf { it.isNotBlank() },
            checklist = ReportRules.checklist(checklist),
            products = (get("consumables_used") as? List<*>).orEmpty().mapNotNull { item ->
                val usage = item as? Map<*, *> ?: return@mapNotNull null
                UsedProduct(
                    name = (usage["name"] as? String)?.takeIf { it.isNotBlank() },
                    unit = (usage["unit"] as? String)?.takeIf { it.isNotBlank() },
                    quantity = usage["quantity_used"].asFiniteDouble() ?: return@mapNotNull null,
                    unitPrice = usage["unit_price"].asFiniteDouble()?.takeIf { it >= 0 },
                )
            },
            photoPaths = (get("photo_paths") as? List<*>).orEmpty().filterIsInstance<String>(),
            signaturePath = getString("signature_path")?.takeIf { it.isNotBlank() },
            ticketId = getString("ticket_id")?.takeIf { it.isNotBlank() },
            isSurvey = get("survey") != null,
        )
    }

    private companion object {
        const val COMPLETED = "completed"
        const val DATE = "date"
        const val MAX_READINGS = 5L

        /** As fotografias são comprimidas até 1,5 MB na App Guimágua (RNF-COM01). */
        const val MAX_PHOTO_BYTES = 2L * 1024 * 1024
    }
}
