package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.data.firestore.PoolDto
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.repository.PoolRepository
import javax.inject.Inject

class FirestorePoolRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : PoolRepository {

    override suspend fun activePoolsOf(clientId: String): Result<List<Pool>> = safeCall {
        // Lista pequena (poucas piscinas por cliente): lida uma vez e ordenada no dispositivo.
        firestore.collection(FirestoreCollections.POOLS)
            .whereEqualTo("client_id", clientId)
            .whereEqualTo("is_active", true)
            .get()
            .await()
            .documents
            .mapNotNull { doc -> doc.toObject(PoolDto::class.java)?.toDomain(doc.id) }
            .sortedBy { it.name.lowercase() }
    }
}
