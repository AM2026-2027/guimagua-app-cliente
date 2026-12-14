package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.data.firestore.ClientDto
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.domain.auth.NewClient
import pt.guimagua.cliente.domain.auth.ProfileUpdate
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.repository.ClientRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Fichas de clientes (`clients`) e o contador `settings/counters`. */
@Singleton
class FirestoreClientRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : ClientRepository {

    private val clients get() = firestore.collection(FirestoreCollections.CLIENTS)

    // 1 leitura. O filtro tem de coincidir com as regras ("user_id == uid").
    override suspend fun findByUserId(userId: String): Result<Client?> = runCatchingFirebase {
        clients.whereEqualTo(USER_ID, userId).limit(1).get().await()
            .documents.firstOrNull()?.toObject(ClientDto::class.java)?.toDomain()
    }

    // 1 leitura. O email é único (o backoffice valida-o) e as regras exigem que seja o da conta.
    override suspend fun findByEmail(email: String): Result<Client?> = runCatchingFirebase {
        clients.whereEqualTo(EMAIL, email).limit(1).get().await()
            .documents.firstOrNull()?.toObject(ClientDto::class.java)?.toDomain()
    }

    override suspend fun link(clientId: String, userId: String): Result<Unit> = runCatchingFirebase {
        clients.document(clientId)
            .update(mapOf(USER_ID to userId, UPDATED_AT to FieldValue.serverTimestamp()))
            .await()
        Unit
    }

    /**
     * Só os campos que as regras deixam o cliente alterar na própria ficha (dados pessoais e de faturação,
     * `name_lower` e `updated_at`). 1 escrita.
     */
    override suspend fun updateProfile(clientId: String, update: ProfileUpdate): Result<Unit> = runCatchingFirebase {
        clients.document(clientId).update(
            mapOf(
                "name" to update.name,
                "name_lower" to update.nameLower,
                "phone" to update.phone,
                "address" to update.address,
                "postal_code" to update.postalCode,
                "city" to update.city,
                "nif" to update.nif,
                UPDATED_AT to FieldValue.serverTimestamp(),
            ),
        ).await()
        Unit
    }

    /**
     * Cria a ficha com o próximo `client_number`, lido e incrementado na mesma transação, como no
     * backoffice (`clientsService.createClient`). Sem contador (nenhum cliente criado no backoffice),
     * a ficha fica sem número.
     */
    override suspend fun create(client: NewClient): Result<Unit> = runCatchingFirebase {
        val counterRef = firestore.collection(FirestoreCollections.SETTINGS).document(FirestoreCollections.COUNTERS_DOC)
        val clientRef = clients.document()
        firestore.runTransaction { transaction ->
            val counter = transaction.get(counterRef)
            val next = if (counter.exists()) (counter.getLong(LAST_CLIENT_NUMBER) ?: 0L) + 1 else null
            if (next != null) {
                transaction.update(
                    counterRef,
                    mapOf(LAST_CLIENT_NUMBER to next, UPDATED_AT to FieldValue.serverTimestamp()),
                )
            }
            val data = buildMap<String, Any?> {
                put("name", client.name)
                put("name_lower", client.nameLower)
                put(EMAIL, client.email)
                put("phone", client.phone)
                put("address", client.address)
                put("postal_code", client.postalCode)
                put("city", client.city)
                put("nif", client.nif)
                put("notes", null)
                put(USER_ID, client.userId)
                put("is_active", true)
                if (next != null) put("client_number", next)
                put("created_at", FieldValue.serverTimestamp())
                put(UPDATED_AT, FieldValue.serverTimestamp())
            }
            transaction.set(clientRef, data)
        }.await()
        Unit
    }

    private companion object {
        const val USER_ID = "user_id"
        const val EMAIL = "email"
        const val UPDATED_AT = "updated_at"
        const val LAST_CLIENT_NUMBER = "last_client_number"
    }
}
