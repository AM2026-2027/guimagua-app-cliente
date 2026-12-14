package pt.guimagua.cliente.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import pt.guimagua.cliente.data.auth.runCatchingFirebase
import pt.guimagua.cliente.data.firestore.FirestoreCollections
import pt.guimagua.cliente.domain.model.Pool
import pt.guimagua.cliente.domain.repository.PoolRepository
import javax.inject.Inject
import javax.inject.Singleton

/** Piscinas do cliente. As regras só deixam ler as piscinas cujo `client_id` é a ficha do próprio cliente. */
@Singleton
class FirestorePoolRepository @Inject constructor(
    private val firestore: FirebaseFirestore,
) : PoolRepository {

    // 1 leitura por piscina. O filtro tem de coincidir com as regras ("client_id == ficha").
    override suspend fun activePools(clientId: String): Result<List<Pool>> = runCatchingFirebase {
        firestore.collection(FirestoreCollections.POOLS).whereEqualTo("client_id", clientId).get().await()
            .documents
            .map { it.toPool() }
            // `is_active` é um campo proposto: sem ele, a piscina conta como ativa.
            .filter { it.isActive }
            .sortedBy { it.label.lowercase() }
    }

    private fun DocumentSnapshot.toPool() = Pool(
        id = id,
        clientId = getString("client_id").orEmpty(),
        name = getString("name"),
        address = getString("local_address").orEmpty(),
        isActive = getBoolean("is_active") ?: true,
    )
}
