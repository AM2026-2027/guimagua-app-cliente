package pt.guimagua.cliente.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.asInstantOrNull
import pt.guimagua.cliente.domain.auth.AuthError
import pt.guimagua.cliente.domain.auth.AuthException
import pt.guimagua.cliente.domain.repository.TicketRepository
import pt.guimagua.cliente.domain.requests.Anomaly
import pt.guimagua.cliente.domain.requests.ClientTicket
import pt.guimagua.cliente.domain.requests.Equipment
import pt.guimagua.cliente.domain.requests.QuoteStatus
import pt.guimagua.cliente.domain.requests.ReporterRole
import pt.guimagua.cliente.domain.requests.RequestType
import pt.guimagua.cliente.domain.requests.TicketPage
import pt.guimagua.cliente.domain.requests.TicketPriority
import pt.guimagua.cliente.domain.requests.TicketStatus
import pt.guimagua.cliente.domain.requests.TicketWrite
import java.time.Instant
import java.util.Date
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Pedidos do cliente (`tickets`). As consultas filtram sempre pelo `client_id` da ficha, como exigem as regras.
 * "Os meus pedidos" precisa do índice composto `tickets` (`client_id` ↑, `created_at` ↓).
 */
@Singleton
class FirestoreTicketRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : TicketRepository {

    private val tickets get() = firestore.collection(FirestoreCollections.TICKETS)

    // Só igualdades: o Firestore serve a consulta sem índice composto. Até 3 leituras.
    override suspend fun openBreakdowns(clientId: String, poolId: String): Result<List<ClientTicket>> = runCatchingFirebase {
        tickets
            .whereEqualTo(CLIENT_ID, clientId)
            .whereEqualTo(POOL_ID, poolId)
            .whereEqualTo(CATEGORY, RequestType.BREAKDOWN.firestoreValue)
            .whereEqualTo(QUOTE_STATUS, QuoteStatus.AWAITING_DIAGNOSIS.firestoreValue)
            .limit(MAX_OPEN)
            .get().await()
            .documents.mapNotNull { it.toTicket() }
    }

    override fun newTicketId(): String = tickets.document().id

    override suspend fun save(write: TicketWrite): Result<Unit> = runCatchingFirebase {
        val ticket = tickets.document(write.ticketId)
        val now = FieldValue.serverTimestamp()
        val task = when (write) {
            is TicketWrite.Create -> ticket.set(
                buildMap {
                    put(CLIENT_ID, write.clientId)
                    put(POOL_ID, write.poolId)
                    put(CATEGORY, write.type.firestoreValue)
                    put(STATUS, TicketStatus.PENDING.firestoreValue)
                    put(PRIORITY, write.priority.firestoreValue)
                    put(DESCRIPTION, write.description)
                    put(PHOTO_PATHS, write.photoPaths)
                    if (write.type == RequestType.BREAKDOWN) {
                        // D-20: o pedido de avaria nasce à espera de diagnóstico, com as avarias agrupadas.
                        put(QUOTE_STATUS, QuoteStatus.AWAITING_DIAGNOSIS.firestoreValue)
                        put(ANOMALIES, write.anomalies.map { it.toFirestore() })
                    }
                    put(CREATED_AT, now)
                    put(UPDATED_AT, now)
                },
            )
            is TicketWrite.AppendAnomalies -> ticket.update(
                buildMap<String, Any> {
                    // arrayUnion não repete avarias iguais: repetir o mesmo envio não as duplica.
                    put(ANOMALIES, FieldValue.arrayUnion(*write.anomalies.map { it.toFirestore() }.toTypedArray()))
                    put(DESCRIPTION, write.description)
                    put(PRIORITY, write.priority.firestoreValue)
                    put(UPDATED_AT, now)
                    if (write.photoPaths.isNotEmpty()) put(PHOTO_PATHS, FieldValue.arrayUnion(*write.photoPaths.toTypedArray()))
                },
            )
        }
        // Sem rede, a escrita fica na fila local e só termina quando o servidor a confirmar; as fotografias
        // precisam do ticket no servidor, por isso a app avisa e o cliente repete (o mesmo id não duplica).
        withTimeoutOrNull(WRITE_TIMEOUT_MS) { task.await() } ?: throw AuthException(AuthError.NETWORK)
        Unit
    }

    // Até [limit] leituras por página.
    override suspend fun page(clientId: String, after: Instant?, limit: Int): Result<TicketPage> = runCatchingFirebase {
        var query = tickets
            .whereEqualTo(CLIENT_ID, clientId)
            .orderBy(CREATED_AT, Query.Direction.DESCENDING)
        if (after != null) query = query.startAfter(Timestamp(after.epochSecond, after.nano))
        val documents = query.limit(limit.toLong()).get().await().documents
        val items = documents.mapNotNull { it.toTicket() }
        val last = documents.lastOrNull()?.get(CREATED_AT).asInstantOrNull()
        TicketPage(items, nextAfter = last.takeIf { documents.size == limit })
    }

    private fun DocumentSnapshot.toTicket(): ClientTicket? {
        if (!exists()) return null
        val rawQuoteStatus = getString(QUOTE_STATUS)
        return ClientTicket(
            id = id,
            poolId = getString(POOL_ID).orEmpty(),
            type = RequestType.fromFirestore(getString(CATEGORY)),
            status = TicketStatus.fromFirestore(getString(STATUS)),
            quoteStatus = QuoteStatus.fromFirestore(rawQuoteStatus),
            rawQuoteStatus = rawQuoteStatus,
            priority = TicketPriority.fromFirestore(getString(PRIORITY)),
            description = getString(DESCRIPTION).orEmpty(),
            anomalies = (get(ANOMALIES) as? List<*>).orEmpty().mapNotNull { (it as? Map<*, *>)?.toAnomaly() },
            photoPaths = (get(PHOTO_PATHS) as? List<*>).orEmpty().filterIsInstance<String>(),
            createdAt = get(CREATED_AT).asInstantOrNull(),
            responseMessage = getString("response_message")?.takeIf { it.isNotBlank() },
            appointmentId = getString("appointment_id")?.takeIf { it.isNotBlank() },
        )
    }

    private fun Map<*, *>.toAnomaly(): Anomaly? {
        val description = (this["description"] as? String)?.takeIf { it.isNotBlank() } ?: return null
        return Anomaly(
            equipment = Equipment.fromFirestore(this["equipment"] as? String),
            description = description,
            priority = TicketPriority.fromFirestore(this["priority"] as? String) ?: TicketPriority.NORMAL,
            reportedBy = this["reported_by"] as? String,
            reporterRole = ReporterRole.fromFirestore(this["reported_by_role"] as? String),
            appointmentId = this["appointment_id"] as? String,
            photoPaths = (this["photo_paths"] as? List<*>).orEmpty().filterIsInstance<String>(),
            reportedAt = this["reported_at"].asInstantOrNull(),
        )
    }

    private fun Anomaly.toFirestore(): Map<String, Any?> = mapOf(
        "equipment" to equipment?.firestoreValue,
        "description" to description,
        "priority" to priority.firestoreValue,
        "reported_by" to reportedBy,
        "reported_by_role" to reporterRole?.firestoreValue,
        "appointment_id" to appointmentId,
        "photo_paths" to photoPaths,
        // Hora do dispositivo: o serverTimestamp não é aceite dentro de uma lista.
        "reported_at" to reportedAt?.let { Timestamp(Date.from(it)) },
    )

    private companion object {
        const val CLIENT_ID = "client_id"
        const val POOL_ID = "pool_id"
        const val CATEGORY = "category"
        const val STATUS = "status"
        const val QUOTE_STATUS = "quote_status"
        const val PRIORITY = "priority"
        const val DESCRIPTION = "description"
        const val PHOTO_PATHS = "photo_paths"
        const val ANOMALIES = "anomalies"
        const val CREATED_AT = "created_at"
        const val UPDATED_AT = "updated_at"
        const val MAX_OPEN = 3L
        const val WRITE_TIMEOUT_MS = 20_000L
    }
}
