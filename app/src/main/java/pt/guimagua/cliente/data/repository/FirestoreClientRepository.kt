package pt.guimagua.cliente.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.firestore.ClientDto
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.domain.model.Client
import pt.guimagua.cliente.domain.repository.ClientRepository
import javax.inject.Inject

class FirestoreClientRepository @Inject constructor(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
) : ClientRepository {

    override val isSignedIn: Boolean
        get() = auth.currentUser != null

    override suspend fun currentClient(): Result<Client?> = safeCall {
        val uid = auth.currentUser?.uid ?: return@safeCall null
        // O cliente só lê a própria ficha: filtro por user_id e um único documento.
        val document = firestore.collection(FirestoreCollections.CLIENTS)
            .whereEqualTo("user_id", uid)
            .limit(1)
            .get()
            .await()
            .documents
            .firstOrNull()
            ?: return@safeCall null
        document.toObject(ClientDto::class.java)?.toDomain(document.id)
    }

    override suspend fun updateProfile(
        clientId: String,
        name: String,
        phone: String,
        address: String,
        nif: String?,
    ): Result<Unit> = safeCall {
        // Só altera os campos permitidos ao próprio cliente; timestamps com serverTimestamp().
        val updates = mapOf<String, Any?>(
            "name" to name.trim(),
            "phone" to phone.trim(),
            "address" to address.trim(),
            "nif" to nif?.trim()?.takeIf { it.isNotEmpty() },
            "updated_at" to FieldValue.serverTimestamp(),
        )
        firestore.collection(FirestoreCollections.CLIENTS)
            .document(clientId)
            .update(updates)
            .await()
        Unit
    }

    override fun signOut() {
        auth.signOut()
    }
}
